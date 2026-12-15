package com.freyza.employee.presentation.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freyza.employee.core.Constants
import com.freyza.employee.core.Result
import com.freyza.employee.core.UIState
import com.freyza.employee.core.state.SessionManager
import com.freyza.employee.core.sync.SyncManager
import com.freyza.employee.core.sync.SyncStep
import com.freyza.employee.core.util.Logger
import com.freyza.employee.core.util.ServerTime
import com.freyza.employee.core.util.SnackbarManager
import com.freyza.employee.domain.repository.ExpenseRepository
import com.freyza.employee.presentation.ui.state.ExpenseUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExpenseViewModel(
  private val sessionManager: SessionManager,
  private val expenseRepository: ExpenseRepository,
  private val serverTime: ServerTime,
  private val syncManager: SyncManager,
  private val snackbarManager: SnackbarManager,
) : ViewModel() {

  companion object {
    const val TAG = "ExpenseViewModel"
  }

  private val _uiState = MutableStateFlow(ExpenseUiState(today = serverTime.nowLocalDateTime()))

  val uiState: StateFlow<ExpenseUiState> = _uiState.onStart {
    refresh()
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = ExpenseUiState(today = serverTime.nowLocalDateTime())
  )

  val currentUser = sessionManager.currentEmployee

  init {
    Logger.d(TAG, "Init")
  }

  fun refresh(forceRefresh: Boolean = false) {
    Logger.d(TAG, "Refreshing data, forceRefresh:$forceRefresh")

    val employeeId = sessionManager.currentEmployee.value?.id
    if (employeeId != null) {
      if (forceRefresh) {
        syncManager.performSync(targets = setOf(SyncStep.EXPENSES), forceRefresh = true)
      }
      loadAllExpenses(employeeId, forceRefresh)
    }
  }

  fun loadAllExpenses(employeeId: String, forceRefresh: Boolean = false) {
    Logger.d(TAG, "Fetching all expenses for emp:$employeeId forceRefresh:$forceRefresh")

    _uiState.update {
      it.copy(expenses = UIState.Loading(it.expenses.data, "Loading your expenses"))
    }

    viewModelScope.launch {
      val result = expenseRepository.getAllExpenses(
        numExpenses = Constants.NUM_RECENT_EXPENSES,
        employeeId = employeeId,
        forceRefresh = forceRefresh,
      )

      when (result) {
        is Result.Success -> {
          _uiState.update {
            it.copy(expenses = UIState.Ready(result.data))
          }
          Logger.i(
            TAG, "${result.data.size} Expenses fetched successfully"
          )
        }

        is Result.Error -> {
          _uiState.update {
            it.copy(
              expenses = UIState.Error(message = "Unable to fetch expenses")
            )
          }
          snackbarManager.showError(result.message)
          Logger.e(TAG, "Cannot fetch expenses: ${result.message}")
        }

        else -> {}
      }
    }
  }
}
