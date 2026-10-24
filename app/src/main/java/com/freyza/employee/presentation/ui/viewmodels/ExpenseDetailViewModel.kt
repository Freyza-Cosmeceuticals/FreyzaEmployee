package com.freyza.employee.presentation.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freyza.employee.core.Result
import com.freyza.employee.core.UIState
import com.freyza.employee.core.state.SessionManager
import com.freyza.employee.core.util.Logger
import com.freyza.employee.core.util.ServerTime
import com.freyza.employee.core.util.SnackbarManager
import com.freyza.employee.domain.model.User
import com.freyza.employee.domain.repository.ExpenseRepository
import com.freyza.employee.presentation.ui.state.ExpenseDetailUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class ExpenseDetailViewModel(
  expenseMonth: LocalDate,
  private val sessionManager: SessionManager,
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

  private fun loadExpenseDetail(month: LocalDate, forceRefresh: Boolean) {
    Logger.d(TAG, "Loading expense detail, forceRefresh: $forceRefresh")

    _uiState.update {
      it.copy(expenseReport = UIState.Loading(it.expenseReport.data, "Loading expense detail"))
    }

    viewModelScope.launch {
      when (val result = expenseRepository.getExpenseReport(month)) {
        is Result.Success -> {
          _uiState.update {
            it.copy(expenseReport = UIState.Ready(result.data))
          }
          Logger.i(TAG, "Expense detail fetched successfully for month: $month")
        }

        is Result.Error -> {
          _uiState.update {
            it.copy(expenseReport = UIState.Error(message = "Unable to fetch expense detail"))
          }
          snackbarManager.showError(result.message)
          Logger.e(TAG, "Cannot fetch expense detail: ${result.message}")
        }

        else -> {}
      }
    }
  }
}
