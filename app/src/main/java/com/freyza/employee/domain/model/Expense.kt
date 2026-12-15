package com.freyza.employee.domain.model

import com.freyza.employee.core.util.Money
import com.freyza.employee.core.util.toMoney
import kotlinx.datetime.LocalDate

data class ExpenseReportSummary(
  val employeeName: String,
  val designation: String,
  val hq: String,
  val division: String,
  val company: String,
  val month: LocalDate,
  val monthYear: String,
  val dailyRecords: List<ExpenseDayRecord>?,
  val isVerified: Boolean,
  val otherExpenses: List<OtherExpenseItem>,
  val travelingTotal: Money,
  val otherExpensesTotal: Money,
  val finalExpenseAmount: Money,
)

data class ExpenseDayRecord(
  val date: LocalDate,
  val dayOfWeek: String,
  val travelledFrom: String?,
  val travelledTo: String?,
  val placeOfWork: String?,
  val travelledBy: String?,
  val fareKm: Float,
  val fareCharges: Money,
  val hqDa: Money,
  val exHqDa: Money,
  val osDa: Money,
  val dayTotal: Money,
  val remarks: String?,
)

data class OtherExpenseItem(
  val serialNumber: Int,
  val description: String,
  val amount: Money,
)

fun defaultOtherExpenseItem() = OtherExpenseItem(
  serialNumber = 1,
  description = "MOBILE AND INTERNET CHARGES",
  amount = "500.0".toMoney()
)

data class SubmitExpenseRequest(
  val other: List<OtherExpenseItem>,
  val verified: Boolean,
)

fun dummyExpenseDayRecord(): ExpenseDayRecord = ExpenseDayRecord(
  date = LocalDate.parse("2026-08-01"),
  dayOfWeek = "SATURDAY",
  travelledFrom = "DARBHANGA",
  travelledTo = "DARBHANGA",
  placeOfWork = "DARBHANGA",
  travelledBy = "BIKE",
  fareKm = 0f,
  fareCharges = "90.0".toMoney(),
  hqDa = "120.0".toMoney(),
  exHqDa = "0.0".toMoney(),
  osDa = "0.0".toMoney(),
  dayTotal = "210.0".toMoney(),
  remarks = null
)

fun dummyExpenseReportSummary(
  isVerified: Boolean = false,
  monthYear: String = "AUGUST 2026",
  finalAmount: Money = "9126.0".toMoney(),
): ExpenseReportSummary = ExpenseReportSummary(
  employeeName = "Mario Mario",
  designation = "FSO",
  hq = "DARBHANGA",
  division = "TRAVELING EXPENSE - DERMA DIVISION",
  company = "Company Name",
  month = LocalDate.parse("2026-08-01"),
  monthYear = monthYear,
  isVerified = isVerified,
  dailyRecords = listOf(dummyExpenseDayRecord()),
  otherExpenses = listOf(
    OtherExpenseItem(1, "MOBILE AND INTERNET CHARGES", "500.0".toMoney())
  ),
  travelingTotal = "8626.00".toMoney(),
  otherExpensesTotal = "500.0".toMoney(),
  finalExpenseAmount = finalAmount
)
