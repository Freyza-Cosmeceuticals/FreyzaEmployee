package com.freyza.employee.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ExpenseReportSummaryDto(
  val employeeName: String,
  val designation: String,
  val hq: String,
  val division: String,
  val company: String,
  val month: String,
  val monthYear: String,
  val dailyRecords: List<ExpenseDayRecordDto>?,
  val isVerified: Boolean,
  val travelingTotal: Double,
  val otherExpenses: List<OtherExpenseItemDto>,
  val otherExpensesTotal: Double,
  val finalExpenseAmount: Double,
)

@Serializable
data class ExpenseDayRecordDto(
  val date: String,
  val dayOfWeek: String,
  val dayType: String,
  val plannedDayType: String,
  val travelledFrom: String?,
  val travelledTo: String?,
  val placeOfWork: String?,
  val travelledBy: String?,
  val fareKm: Float,
  val fareCharges: Double,
  val hqDa: Double,
  val exHqDa: Double,
  val osDa: Double,
  val dayTotal: Double,
  val remarks: String?,
)

@Serializable
data class OtherExpenseItemDto(
  val serialNumber: Int,
  val description: String,
  val amount: Double,
)

@Serializable
data class SubmitExpenseRequestDto(
  val other: List<OtherExpenseItemDto>,
  val verified: Boolean,
)
