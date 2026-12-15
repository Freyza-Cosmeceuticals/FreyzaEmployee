package com.freyza.employee.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.freyza.employee.data.local.entities.ExpenseDayRecordEntity
import com.freyza.employee.data.local.entities.ExpenseEntity
import com.freyza.employee.data.local.entities.ExpenseWithDetailsEntity
import com.freyza.employee.data.local.entities.OtherExpenseItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface ExpenseDao {
  @Transaction
  @Query("SELECT * FROM expenses WHERE employeeId = :employeeId ORDER BY month DESC")
  fun getExpensesFlow(employeeId: String): Flow<List<ExpenseWithDetailsEntity>>

  @Transaction
  @Query("SELECT * FROM expenses WHERE employeeId = :employeeId ORDER BY month DESC")
  suspend fun getExpenses(employeeId: String): List<ExpenseWithDetailsEntity>

  @Transaction
  @Query("SELECT * FROM expenses WHERE employeeId = :employeeId AND month = :month LIMIT 1")
  suspend fun getExpenseByMonth(employeeId: String, month: LocalDate): ExpenseWithDetailsEntity?

  @Upsert
  suspend fun upsertExpense(expense: ExpenseEntity)

  @Upsert
  suspend fun upsertDayRecords(records: List<ExpenseDayRecordEntity>)

  @Upsert
  suspend fun upsertOtherExpenses(items: List<OtherExpenseItemEntity>)

  @Query("DELETE FROM expense_day_records WHERE expenseId = :expenseId")
  suspend fun deleteDayRecordsForExpense(expenseId: String)

  @Query("DELETE FROM other_expense_items WHERE expenseId = :expenseId")
  suspend fun deleteOtherExpensesForExpense(expenseId: String)

  @Transaction
  suspend fun insertExpenseWithDetails(
    expense: ExpenseEntity,
    records: List<ExpenseDayRecordEntity>,
    otherItems: List<OtherExpenseItemEntity>,
  ) {
    upsertExpense(expense)
    deleteDayRecordsForExpense(expense.id)
    if (records.isNotEmpty()) {
      upsertDayRecords(records)
    }
    deleteOtherExpensesForExpense(expense.id)
    if (otherItems.isNotEmpty()) {
      upsertOtherExpenses(otherItems)
    }
  }

  @Transaction
  suspend fun replaceAllExpenses(
    employeeId: String,
    expensesWithDetails: List<Triple<ExpenseEntity, List<ExpenseDayRecordEntity>, List<OtherExpenseItemEntity>>>,
  ) {
    for ((expense, records, items) in expensesWithDetails) {
      insertExpenseWithDetails(expense, records, items)
    }
  }

  @Query("DELETE FROM expenses")
  suspend fun clearAll()
}
