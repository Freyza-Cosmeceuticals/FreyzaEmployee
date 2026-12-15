package com.freyza.employee.presentation.ui.authenticated.expense

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.freyza.employee.BuildConfig
import com.freyza.employee.R
import com.freyza.employee.core.UIState
import com.freyza.employee.core.util.Logger
import com.freyza.employee.core.util.ServerTime
import com.freyza.employee.core.util.toCurrencyString
import com.freyza.employee.core.util.toMoney
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.dummyExpenseReportSummary
import com.freyza.employee.presentation.ui.authenticated.expense.composables.ExpenseListCard
import com.freyza.employee.presentation.ui.composables.FreyzaExpenseAppBar
import com.freyza.employee.presentation.ui.composables.LoadingIndicator
import com.freyza.employee.presentation.ui.composables.Skeleton
import com.freyza.employee.presentation.ui.state.ExpenseUiState
import com.freyza.employee.presentation.ui.theme.FreyzaEmployeeTheme
import com.freyza.employee.presentation.ui.viewmodels.ExpenseViewModel
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExpenseScreenRoute(
  modifier: Modifier = Modifier,
  viewModel: ExpenseViewModel = koinViewModel(),
  onNavigateToExpenseDetail: (month: LocalDate) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

  if (currentUser == null) {
    Logger.e("ExpenseScreenRoute", "Invalid User/Session on expense screen")
    Skeleton(modifier = Modifier.padding(dimensionResource(R.dimen.screen_padding)))
  } else {
    ExpenseScreen(
      uiState = uiState,
      onRefresh = { viewModel.refresh(true) },
      modifier = modifier,
      onNavigateToExpenseDetail = onNavigateToExpenseDetail
    )
  }
}

@Composable
fun ExpenseScreen(
  uiState: ExpenseUiState,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
  onNavigateToExpenseDetail: (month: LocalDate) -> Unit,
) {
  Scaffold(
    topBar = { FreyzaExpenseAppBar() }
  ) { paddingValues ->
    PullToRefreshBox(
      isRefreshing = uiState.expenses is UIState.Loading,
      onRefresh = onRefresh,
      modifier = modifier
        .fillMaxSize()
        .padding(paddingValues),
    ) {
      LazyColumn(
        contentPadding = PaddingValues(dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(
          dimensionResource(R.dimen.default_spacing).times(2), Alignment.Top
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxSize()
          .imePadding()
      ) {
        when (val result = uiState.expenses) {
          is UIState.Ready -> {
            val expenseList = result.data ?: emptyList()
            if (expenseList.isEmpty()) {
              item("empty_state") {
                Box(
                  modifier = Modifier
                    .fillParentMaxSize()
                    .padding(32.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "No expense records found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                  )
                }
              }
            } else {
              items(
                items = expenseList,
                key = { "expense_${it.monthYear}" }
              ) { expense ->
                ExpenseListCard(
                  expense = expense,
                  onClick = {
                    onNavigateToExpenseDetail(expense.month)
                  }
                )
              }
            }

            if (BuildConfig.DEBUG) {
              result.data?.forEach {
                item("debug_${it.monthYear}") {
                  DebugExpense(it)
                }
              }

              item("debug_keyboard") {
                OutlinedTextField("", {})
              }
            }
          }

          is UIState.Loading -> {
            item("loading") {
              LoadingIndicator(
                Modifier
                  .fillParentMaxSize()
                  .padding(dimensionResource(R.dimen.screen_padding)),
                message = "Loading Expenses"
              )
            }
          }

          is UIState.Error -> {
            item("error_text") {
              Column(
                modifier = Modifier
                  .fillParentMaxSize()
                  .padding(dimensionResource(R.dimen.screen_padding).times(2)),
                verticalArrangement = Arrangement.spacedBy(
                  dimensionResource(R.dimen.default_spacing).times(2)
                ),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text("Error Loading Expenses")
                FilledTonalButton(onClick = onRefresh) {
                  Text("Retry")
                }
              }
            }
          }

          else -> {}
        }
      }
    }
  }
}

@Composable
private fun DebugExpense(expense: ExpenseReportSummary?, modifier: Modifier = Modifier) {
  Card(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(8.dp)) {
      if (expense == null) {
        Text("No Expense Report Summary")
      } else {
        Text("Employee: ${expense.employeeName}", fontFamily = FontFamily.Monospace)
        Text("Month: ${expense.monthYear}")
        Text("Designation: ${expense.designation}")
        Text("HQ: ${expense.hq}")
        Text("Verified: ${expense.isVerified}")
        Text("Traveling Total: ${expense.travelingTotal.toCurrencyString()}")
        Text("Other Expenses Total: ${expense.otherExpensesTotal.toCurrencyString()}")
        Text("Final Amount: ${expense.finalExpenseAmount.toCurrencyString()}")
        Text("Daily Records Count: ${expense.dailyRecords?.size}")
        Text("Other Expenses Count: ${expense.otherExpenses.size}")
      }
    }
  }
}

@Preview(showSystemUi = false, showBackground = true)
@Composable
private fun ExpenseScreenPreview() {
  FreyzaEmployeeTheme {
    ExpenseScreen(
      uiState = ExpenseUiState(
        today = ServerTime().nowLocalDateTime(),
        expenses = UIState.Ready(
          listOf(
            dummyExpenseReportSummary(
              isVerified = false,
              monthYear = "AUGUST 2026",
              finalAmount = "9126.00".toMoney()
            ),
            dummyExpenseReportSummary(
              isVerified = true,
              monthYear = "JULY 2026",
              finalAmount = "8450.00".toMoney()
            )
          )
        )
      ),
      onRefresh = {},
      onNavigateToExpenseDetail = {}
    )
  }
}

@Preview(showSystemUi = false, showBackground = true)
@Composable
private fun ExpenseScreenPreviewLoading() {
  FreyzaEmployeeTheme {
    ExpenseScreen(
      uiState = ExpenseUiState(
        today = ServerTime().nowLocalDateTime(),
        expenses = UIState.Loading(null, "Loading expenses...")
      ),
      onRefresh = {},
      onNavigateToExpenseDetail = {}
    )
  }
}
