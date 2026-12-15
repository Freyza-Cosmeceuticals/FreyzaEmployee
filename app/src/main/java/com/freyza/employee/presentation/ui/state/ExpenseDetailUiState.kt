package com.freyza.employee.presentation.ui.state

import com.freyza.employee.core.UIState
import com.freyza.employee.core.util.ServerTime
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.dummyExpenseReportSummary
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class UserOtherExpenseInput(
  val id: String = java.util.UUID.randomUUID().toString(),
  val description: String = "",
  val amount: String = "",

  )

fun defaultUserOtherExpenseInput(): List<UserOtherExpenseInput> = listOf(
  UserOtherExpenseInput(
    description = "MOBILE AND INTERNET CHARGES",
    amount = "500.0"
  )
)

data class ExpenseDetailUiState(
  val today: LocalDateTime,
  val expenseMonth: LocalDate,
  val expenseReport: UIState<ExpenseReportSummary> = UIState.Idle(),
  val isConfirmed: Boolean = false,
  val userOtherExpenses: List<UserOtherExpenseInput> = emptyList(),
  val isSubmitting: Boolean = false,
)

fun dummyExpenseDetailUiState(
  serverTime: ServerTime = ServerTime(),
) = ExpenseDetailUiState(
  today = serverTime.nowLocalDateTime(),
  expenseMonth = LocalDate.parse("2026-08-01"),
  expenseReport = UIState.Ready(dummyExpenseReportSummary()),
  userOtherExpenses = listOf(
    UserOtherExpenseInput(description = "TRAVEL CONVEYANCE", amount = "300.0")
  )
)
