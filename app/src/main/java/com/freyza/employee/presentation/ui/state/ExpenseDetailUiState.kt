package com.freyza.employee.presentation.ui.state

import com.freyza.employee.core.UIState
import com.freyza.employee.core.util.ServerTime
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.dummyExpenseReportSummary
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class ExpenseDetailUiState(
  val today: LocalDateTime,
  val expenseMonth: LocalDate,
  val expenseReport: UIState<ExpenseReportSummary> = UIState.Idle(),
)

fun dummyExpenseDetailUiState(
  serverTime: ServerTime = ServerTime(),
) = ExpenseDetailUiState(
  today = serverTime.nowLocalDateTime(),
  expenseMonth = LocalDate.parse("2026-08-01"),
  expenseReport = UIState.Ready(dummyExpenseReportSummary()),
)
