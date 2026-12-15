package com.freyza.employee.data.local.entities

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.datetime.LocalDate

@Entity(
  tableName = "expenses",
  indices = [Index(value = ["employeeId", "month"], unique = true)]
)
data class ExpenseEntity(
  @PrimaryKey val id: String,
  val employeeId: String,
  val employeeName: String,
  val designation: String,
  val hq: String,
  val division: String,
  val company: String,
  val month: LocalDate,
  val monthYear: String,
  val isVerified: Boolean,
  val travelingTotal: Double,
  val otherExpensesTotal: Double,
  val finalExpenseAmount: Double,
)

@Entity(
  tableName = "expense_day_records",
  primaryKeys = ["expenseId", "date"],
  foreignKeys = [
    ForeignKey(
      entity = ExpenseEntity::class,
      parentColumns = ["id"],
      childColumns = ["expenseId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("expenseId"), Index("date")]
)
data class ExpenseDayRecordEntity(
  val expenseId: String,
  val date: LocalDate,
  val dayOfWeek: String,
  val travelledFrom: String? = null,
  val travelledTo: String? = null,
  val placeOfWork: String? = null,
  val travelledBy: String? = null,
  val fareKm: Float = 0f,
  val fareCharges: Double = 0.0,
  val hqDa: Double = 0.0,
  val exHqDa: Double = 0.0,
  val osDa: Double = 0.0,
  val dayTotal: Double = 0.0,
  val remarks: String? = null,
)

@Entity(
  tableName = "other_expense_items",
  primaryKeys = ["expenseId", "serialNumber"],
  foreignKeys = [
    ForeignKey(
      entity = ExpenseEntity::class,
      parentColumns = ["id"],
      childColumns = ["expenseId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("expenseId")]
)
data class OtherExpenseItemEntity(
  val expenseId: String,
  val serialNumber: Int,
  val description: String,
  val amount: Double,
)

data class ExpenseWithDetailsEntity(
  @Embedded val expense: ExpenseEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "expenseId"
  )
  val dailyRecords: List<ExpenseDayRecordEntity>,
  @Relation(
    parentColumn = "id",
    entityColumn = "expenseId"
  )
  val otherExpenses: List<OtherExpenseItemEntity>,
)
