package com.freyza.employee.domain.repository

import com.freyza.employee.core.Constants
import com.freyza.employee.core.Result
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.SubmitExpenseRequest
import kotlinx.datetime.LocalDate

interface ExpenseRepository {
  suspend fun getAllExpenses(
    numExpenses: Int = Constants.NUM_RECENT_EXPENSES,
    employeeId: String,
    forceRefresh: Boolean = false,
  ): Result<List<ExpenseReportSummary>>

  suspend fun getExpenseReport(month: LocalDate? = null, forceRefresh: Boolean = false): Result<ExpenseReportSummary>

  suspend fun submitExpenseReport(
    month: String? = null,
    submitExpense: SubmitExpenseRequest,
  ): Result<Unit>

  suspend fun refreshExpenses(
    employeeId: String,
    numExpenses: Int = Constants.NUM_RECENT_EXPENSES,
  ): Result<Unit>
}
