package com.freyza.employee.presentation.ui.state

import com.freyza.employee.core.UIState
import com.freyza.employee.domain.model.ExpenseReportSummary
import kotlinx.datetime.LocalDateTime

data class ExpenseUiState(
  val today: LocalDateTime,
  val expenses: UIState<List<ExpenseReportSummary>> = UIState.Idle(),
)
