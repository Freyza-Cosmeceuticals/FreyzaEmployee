package com.freyza.employee.domain.repository

import com.freyza.employee.core.Result
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.SubmitExpenseRequest
import kotlinx.datetime.LocalDate

interface ExpenseRepository {
  suspend fun getAllExpenses(
    numExpenses: Int,
    employeeId: String,
    forceRefresh: Boolean = false,
  ): Result<List<ExpenseReportSummary>>

  suspend fun getExpenseReport(month: LocalDate? = null): Result<ExpenseReportSummary>
  suspend fun submitExpenseReport(
    month: String? = null,
    submitExpense: SubmitExpenseRequest,
  ): Result<Unit>
}
