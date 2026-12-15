package com.freyza.employee.data.repository

import com.freyza.employee.core.AppConfig
import com.freyza.employee.core.Result
import com.freyza.employee.core.network.ApiErrorResponse
import com.freyza.employee.core.network.ApiException
import com.freyza.employee.core.network.safeApiCall
import com.freyza.employee.core.state.SessionManager
import com.freyza.employee.core.util.Logger
import com.freyza.employee.data.local.dao.ExpenseDao
import com.freyza.employee.data.mappers.toDomain
import com.freyza.employee.data.mappers.toDto
import com.freyza.employee.data.mappers.toEntities
import com.freyza.employee.data.network.dto.ExpenseReportSummaryDto
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.SubmitExpenseRequest
import com.freyza.employee.domain.repository.ExpenseRepository
import io.github.jan.supabase.auth.Auth
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExpenseSummaryResponse(
  @SerialName("success") val success: Boolean,
  @SerialName("data") val data: List<ExpenseReportSummaryDto>,
)

class ExpenseRepositoryImpl(
  private val httpClient: HttpClient,
  private val appConfig: AppConfig,
  private val auth: Auth,
  private val expenseDao: ExpenseDao,
  private val sessionManager: SessionManager,
) : ExpenseRepository {

  companion object {
    const val TAG = "ExpenseRepo"
  }

  override suspend fun getAllExpenses(
    numExpenses: Int,
    employeeId: String,
    forceRefresh: Boolean,
  ): Result<List<ExpenseReportSummary>> {
    val cached = expenseDao.getExpenses(employeeId)
    if (cached.isNotEmpty() && !forceRefresh) {
      Logger.d(TAG, "Cache hit for all expenses: ${cached.size} records")
      return Result.Success(cached.map { it.toDomain() })
    }

    val refreshResult = refreshExpenses(employeeId, numExpenses)
    if (refreshResult is Result.Error && cached.isNotEmpty()) {
      Logger.w(TAG, "Network refresh failed, falling back to cached expenses")
      return Result.Success(cached.map { it.toDomain() })
    }

    val fresh = expenseDao.getExpenses(employeeId)
    return Result.Success(fresh.map { it.toDomain() })
  }

  override suspend fun refreshExpenses(
    employeeId: String,
    numExpenses: Int,
  ): Result<Unit> {
    return safeApiCall(TAG, auth) { token ->
      val response = httpClient.get("${appConfig.apiUrl}/api/expense/summary") {
        header(HttpHeaders.Authorization, "Bearer $token")
        contentType(ContentType.Application.Json)
//          parameter("months", listOf("").joinToString(","))
        parameter("limit", numExpenses)
        parameter("employeeId", employeeId)
      }

      if (!response.status.isSuccess()) {
        val error = try {
          response.body<ApiErrorResponse>()
        } catch (e: Exception) {
          ApiErrorResponse(message = response.status.description)
        }
        Logger.e(TAG, "API Error: ${response.status} - $error")
        throw ApiException(response.status.value, error, error.message)
      }

      val expenseResponse = response.body<ExpenseSummaryResponse>()
      if (expenseResponse.success) {
        val dtos = expenseResponse.data
        val triples = dtos.map { dto ->
          val domain = dto.toDomain()
          domain.toEntities(employeeId)
        }
        expenseDao.replaceAllExpenses(employeeId, triples)
      } else {
        throw Exception("Something went wrong")
      }
    }
  }

  override suspend fun getExpenseReport(
    month: LocalDate?,
    forceRefresh: Boolean,
  ): Result<ExpenseReportSummary> {
    val employee = sessionManager.currentEmployee.value
    val employeeId = employee?.id

    if (employeeId != null && month != null) {
      val cached = expenseDao.getExpenseByMonth(employeeId, month)
      if (cached != null && cached.dailyRecords.isNotEmpty() && !forceRefresh) {
        Logger.d(TAG, "Cache hit for expense report month: $month")
        return Result.Success(cached.toDomain())
      }
    }

    return safeApiCall(TAG, auth) { token ->
      val response = httpClient.get("${appConfig.apiUrl}/api/expense") {
        header(HttpHeaders.Authorization, "Bearer $token")
        contentType(ContentType.Application.Json)

        if (month != null) {
          parameter("month", month.format(LocalDate.Formats.ISO))
        }
      }

      if (!response.status.isSuccess()) {
        val error = try {
          response.body<ApiErrorResponse>()
        } catch (e: Exception) {
          ApiErrorResponse(message = response.status.description)
        }
        Logger.e(TAG, "API Error: ${response.status} - $error")
        throw ApiException(
          response.status.value, error, error.message
        )
      }

      val dto = response.body<ExpenseReportSummaryDto>()
      val domain = dto.toDomain()
      if (employeeId != null) {
        val (expenseEntity, recordEntities, itemEntities) = domain.toEntities(employeeId)
        expenseDao.insertExpenseWithDetails(expenseEntity, recordEntities, itemEntities)
      }

      domain
    }
  }

  override suspend fun submitExpenseReport(
    month: String?,
    submitExpense: SubmitExpenseRequest,
  ): Result<Unit> {
    return safeApiCall(TAG, auth) { token ->
      val response = httpClient.post("${appConfig.apiUrl}/api/expense") {
        header(HttpHeaders.Authorization, "Bearer $token")
        contentType(ContentType.Application.Json)

        if (!month.isNullOrEmpty()) {
          parameter("month", month)
        }
        setBody(submitExpense.toDto())
      }

      if (!response.status.isSuccess()) {
        val error = try {
          response.body<ApiErrorResponse>()
        } catch (e: Exception) {
          ApiErrorResponse(message = response.status.description)
        }
        Logger.e(TAG, "API Error: ${response.status} - $error")
        throw ApiException(
          response.status.value, error, error.message
        )
      }
    }
  }
}
