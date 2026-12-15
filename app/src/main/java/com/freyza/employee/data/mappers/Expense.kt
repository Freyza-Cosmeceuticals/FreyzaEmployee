package com.freyza.employee.data.mappers

import com.freyza.employee.core.util.toCurrencyString
import com.freyza.employee.core.util.toMoney
import com.freyza.employee.data.local.entities.ExpenseDayRecordEntity
import com.freyza.employee.data.local.entities.ExpenseEntity
import com.freyza.employee.data.local.entities.ExpenseWithDetailsEntity
import com.freyza.employee.data.local.entities.OtherExpenseItemEntity
import com.freyza.employee.data.network.dto.ExpenseDayRecordDto
import com.freyza.employee.data.network.dto.ExpenseReportSummaryDto
import com.freyza.employee.data.network.dto.OtherExpenseItemDto
import com.freyza.employee.data.network.dto.SubmitExpenseRequestDto
import com.freyza.employee.domain.model.ExpenseDayRecord
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.OtherExpenseItem
import com.freyza.employee.domain.model.SubmitExpenseRequest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format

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

fun ExpenseReportSummary.toEntities(employeeId: String): Triple<ExpenseEntity, List<ExpenseDayRecordEntity>, List<OtherExpenseItemEntity>> {
  val expenseId = "${employeeId}_${month.format(LocalDate.Formats.ISO)}"
  val expenseEntity = ExpenseEntity(
    id = expenseId,
    employeeId = employeeId,
    employeeName = employeeName,
    designation = designation,
    hq = hq,
    division = division,
    company = company,
    month = month,
    monthYear = monthYear,
    isVerified = isVerified,
    travelingTotal = travelingTotal.amount.toDouble(),
    otherExpensesTotal = otherExpensesTotal.amount.toDouble(),
    finalExpenseAmount = finalExpenseAmount.amount.toDouble(),
  )

  val recordEntities = dailyRecords?.map { record ->
    ExpenseDayRecordEntity(
      expenseId = expenseId,
      date = record.date,
      dayOfWeek = record.dayOfWeek,
      travelledFrom = record.travelledFrom,
      travelledTo = record.travelledTo,
      placeOfWork = record.placeOfWork,
      travelledBy = record.travelledBy,
      fareKm = record.fareKm,
      fareCharges = record.fareCharges.amount.toDouble(),
      hqDa = record.hqDa.amount.toDouble(),
      exHqDa = record.exHqDa.amount.toDouble(),
      osDa = record.osDa.amount.toDouble(),
      dayTotal = record.dayTotal.amount.toDouble(),
      remarks = record.remarks,
    )
  } ?: emptyList()

  val itemEntities = otherExpenses.map { item ->
    OtherExpenseItemEntity(
      expenseId = expenseId,
      serialNumber = item.serialNumber,
      description = item.description,
      amount = item.amount.amount.toDouble(),
    )
  }

  return Triple(expenseEntity, recordEntities, itemEntities)
}

fun ExpenseWithDetailsEntity.toDomain(): ExpenseReportSummary {
  return ExpenseReportSummary(
    employeeName = expense.employeeName,
    designation = expense.designation,
    hq = expense.hq,
    division = expense.division,
    company = expense.company,
    month = expense.month,
    monthYear = expense.monthYear,
    dailyRecords = if (dailyRecords.isNotEmpty()) dailyRecords.map { it.toDomain() } else null,
    isVerified = expense.isVerified,
    otherExpenses = otherExpenses.map { it.toDomain() },
    travelingTotal = expense.travelingTotal.toMoney(),
    otherExpensesTotal = expense.otherExpensesTotal.toMoney(),
    finalExpenseAmount = expense.finalExpenseAmount.toMoney(),
  )
}

fun ExpenseDayRecordEntity.toDomain() = ExpenseDayRecord(
  date = date,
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
  remarks = remarks,
)

fun OtherExpenseItemEntity.toDomain() = OtherExpenseItem(
  serialNumber = serialNumber,
  description = description,
  amount = amount.toMoney(),
)
