package com.freyza.employee.data.mappers

import com.freyza.employee.core.util.toCurrencyString
import com.freyza.employee.core.util.toMoney
import com.freyza.employee.data.network.dto.ExpenseDayRecordDto
import com.freyza.employee.data.network.dto.ExpenseReportSummaryDto
import com.freyza.employee.data.network.dto.OtherExpenseItemDto
import com.freyza.employee.data.network.dto.SubmitExpenseRequestDto
import com.freyza.employee.domain.model.ExpenseDayRecord
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.OtherExpenseItem
import com.freyza.employee.domain.model.SubmitExpenseRequest
import kotlinx.datetime.LocalDate


fun ExpenseReportSummaryDto.toDomain() = ExpenseReportSummary(
  employeeName = employeeName,
  designation = designation,
  hq = hq,
  division = division,
  company = company,
  month = LocalDate.parse(month),
  monthYear = monthYear,
  dailyRecords = dailyRecords?.map { it.toDomain() },
  isVerified = isVerified,
  otherExpenses = otherExpenses.map { it.toDomain() },
  travelingTotal = travelingTotal.toMoney(),
  otherExpensesTotal = otherExpensesTotal.toMoney(),
  finalExpenseAmount = finalExpenseAmount.toMoney()
)

fun ExpenseDayRecordDto.toDomain() = ExpenseDayRecord(
  date = LocalDate.parse(date),
  dayOfWeek = dayOfWeek,
  travelledFrom = travelledFrom,
  travelledTo = travelledTo,
  placeOfWork = placeOfWork,
  travelledBy = travelledBy,
  fareKm = fareKm,
  fareCharges = fareCharges.toMoney(),
  hqDa = hqDa.toMoney(),
  exHqDa = exHqDa.toMoney(),
  osDa = osDa.toMoney(),
  dayTotal = dayTotal.toMoney(),
  remarks = remarks
)


fun OtherExpenseItemDto.toDomain() = OtherExpenseItem(
  serialNumber = serialNumber,
  description = description,
  amount = amount.toMoney()
)

fun OtherExpenseItem.toDto() = OtherExpenseItemDto(
  serialNumber = serialNumber,
  description = description,
  amount = amount.toCurrencyString().toDouble()
)

fun SubmitExpenseRequest.toDto() = SubmitExpenseRequestDto(
  other = other.map { it.toDto() },
  verified = verified
)
