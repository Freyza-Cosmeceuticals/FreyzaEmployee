package com.freyza.employee.presentation.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freyza.employee.core.Result
import com.freyza.employee.core.UIState
import com.freyza.employee.core.state.SessionManager
import com.freyza.employee.core.util.Logger
import com.freyza.employee.core.util.ServerTime
import com.freyza.employee.core.util.SnackbarManager
import com.freyza.employee.core.util.toMoney
import com.freyza.employee.domain.model.OtherExpenseItem
import com.freyza.employee.domain.model.SubmitExpenseRequest
import com.freyza.employee.domain.model.User
import com.freyza.employee.domain.model.defaultOtherExpenseItem
import com.freyza.employee.domain.repository.ExpenseRepository
import com.freyza.employee.presentation.ui.state.ExpenseDetailUiState
import com.freyza.employee.presentation.ui.state.UserOtherExpenseInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import java.math.BigDecimal

class ExpenseDetailViewModel(
  expenseMonth: LocalDate,
  sessionManager: SessionManager,
  private val expenseRepository: ExpenseRepository,
  private val serverTime: ServerTime,
  private val snackbarManager: SnackbarManager,
) : ViewModel() {

  companion object {
    const val TAG = "ExpenseDetailViewModel"
  }

  val currentUser: StateFlow<User?> = sessionManager.currentEmployee

  private val _uiState = MutableStateFlow(
    ExpenseDetailUiState(
      today = serverTime.nowLocalDateTime(),
      expenseMonth = expenseMonth
    )
  )

  val uiState: StateFlow<ExpenseDetailUiState> = _uiState.onStart {
    refresh()
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = ExpenseDetailUiState(
      today = serverTime.nowLocalDateTime(),
      expenseMonth = expenseMonth
    )
  )

  fun refresh(forceRefresh: Boolean = false) {
    Logger.d(TAG, "Refreshing, forceRefresh: $forceRefresh")
    loadExpenseDetail(_uiState.value.expenseMonth, forceRefresh)
  }

  fun updateConfirmation(confirmed: Boolean) {
    _uiState.update { it.copy(isConfirmed = confirmed) }
  }

  fun addUserOtherExpense() {
    _uiState.update {
      it.copy(userOtherExpenses = it.userOtherExpenses + UserOtherExpenseInput())
    }
  }

  fun removeUserOtherExpense(id: String) {
    _uiState.update { state ->
      state.copy(userOtherExpenses = state.userOtherExpenses.filter { it.id != id })
    }
  }

  fun updateUserOtherExpenseDescription(id: String, description: String) {
    _uiState.update { state ->
      state.copy(
        userOtherExpenses = state.userOtherExpenses.map {
          if (it.id == id) it.copy(description = description) else it
        }
      )
    }
  }

  fun updateUserOtherExpenseAmount(id: String, amount: String) {
    _uiState.update { state ->
      state.copy(
        userOtherExpenses = state.userOtherExpenses.map {
          if (it.id == id) it.copy(amount = amount) else it
        }
      )
    }
  }

  fun submitExpense() {
    val currentState = _uiState.value

    if (currentState.expenseReport.data?.isVerified == true) {
      snackbarManager.showError("The expense is already verified. Cannot submit.")
      return
    }
    if (!currentState.isConfirmed) {
      snackbarManager.showError("Please confirm all details are true before submitting")
      return
    }

    // Validate user-added other expenses
    for ((_, description, amount) in currentState.userOtherExpenses) {
      if (description.isBlank()) {
        snackbarManager.showError("Description cannot be blank for additional other expenses")
        return
      }
      val amountBigDec = try {
        amount.toBigDecimalOrNull()
      } catch (_: Exception) {
        null
      }
      if (amountBigDec == null || (amountBigDec <= BigDecimal.ZERO)) {
        snackbarManager.showError("Please enter a valid amount for additional other expenses")
        return
      }
    }

    _uiState.update { it.copy(isSubmitting = true) }

    viewModelScope.launch {
      val fixedItem = defaultOtherExpenseItem()

      val userItems = currentState.userOtherExpenses.mapIndexed { index, input ->
        OtherExpenseItem(
          serialNumber = index + 2,
          description = input.description.trim(),
          amount = input.amount.toMoney()
        )
      }

      val request = SubmitExpenseRequest(
        other = listOf(fixedItem) + userItems,
        verified = true
      )

      val monthStr = currentState.expenseMonth.format(LocalDate.Formats.ISO)

      when (val result = expenseRepository.submitExpenseReport(monthStr, request)) {
        is Result.Success -> {
          snackbarManager.showSuccess(result.message ?: "Expense submitted successfully")
          _uiState.update { it.copy(isSubmitting = false, isConfirmed = false) }
          refresh(forceRefresh = true)
        }

        is Result.Error -> {
          snackbarManager.showError(result.message)
          _uiState.update { it.copy(isSubmitting = false) }
        }

        else -> {
          _uiState.update { it.copy(isSubmitting = false) }
        }
      }
    }
  }

  private fun loadExpenseDetail(month: LocalDate, forceRefresh: Boolean) {
    Logger.d(TAG, "Loading expense detail, forceRefresh: $forceRefresh")

    _uiState.update {
      it.copy(expenseReport = UIState.Loading(it.expenseReport.data, "Loading expense detail"))
    }

    viewModelScope.launch {
      when (val result = expenseRepository.getExpenseReport(month, forceRefresh = forceRefresh)) {
        is Result.Success -> {
          val serverOther = result.data.otherExpenses
          val existingUserInputs = serverOther
            .asSequence()
            .filter { it.serialNumber > 1 }
            .map {
              UserOtherExpenseInput(
                description = it.description,
                amount = it.amount.amount.toPlainString()
              )
            }
            .toList()

          _uiState.update {
            it.copy(
              expenseReport = UIState.Ready(result.data),
              userOtherExpenses = it.userOtherExpenses.ifEmpty { existingUserInputs }
            )
          }
          Logger.i(TAG, "Expense detail fetched successfully for month: $month")
        }

        is Result.Error -> {
          _uiState.update {
            it.copy(expenseReport = UIState.Error(message = "Unable to fetch expense details: ${result.message}"))
          }
          snackbarManager.showError(result.message)
          Logger.e(TAG, "Cannot fetch expense detail: ${result.message}")
        }

        else -> {}
      }
    }
  }
}
