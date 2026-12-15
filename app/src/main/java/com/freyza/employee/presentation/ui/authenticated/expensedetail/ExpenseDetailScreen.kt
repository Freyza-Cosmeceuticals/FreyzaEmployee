package com.freyza.employee.presentation.ui.authenticated.expensedetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.freyza.employee.BuildConfig
import com.freyza.employee.R
import com.freyza.employee.core.UIState
import com.freyza.employee.core.util.DateFormatter
import com.freyza.employee.core.util.Logger
import com.freyza.employee.core.util.toCurrencyString
import com.freyza.employee.core.util.toDouble
import com.freyza.employee.core.util.toMoney
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.User
import com.freyza.employee.domain.model.dummyExpenseReportSummary
import com.freyza.employee.domain.model.dummyUserEmployee
import com.freyza.employee.presentation.ui.authenticated.expensedetail.composables.ExpenseDetailListItem
import com.freyza.employee.presentation.ui.composables.FreyzaExpenseDetailAppBar
import com.freyza.employee.presentation.ui.composables.LoadingIndicator
import com.freyza.employee.presentation.ui.composables.Skeleton
import com.freyza.employee.presentation.ui.state.ExpenseDetailUiState
import com.freyza.employee.presentation.ui.state.dummyExpenseDetailUiState
import com.freyza.employee.presentation.ui.theme.FreyzaEmployeeTheme
import com.freyza.employee.presentation.ui.viewmodels.ExpenseDetailViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun ExpenseDetailScreenRoute(
  modifier: Modifier = Modifier,
  viewModel: ExpenseDetailViewModel = koinViewModel(),
  onNavigateUp: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

  if (currentUser == null) {
    Logger.e("ExpenseDetailScreenRoute", "Invalid User/Session on expense detail screen")
    Skeleton(modifier = Modifier.padding(dimensionResource(R.dimen.screen_padding)))
  } else {
    ExpenseDetailScreen(
      uiState = uiState,
      user = currentUser!!,
      onRefresh = { viewModel.refresh(true) },
      onNavigateUp = onNavigateUp,
      onUpdateConfirmation = viewModel::updateConfirmation,
      onAddOtherExpense = viewModel::addUserOtherExpense,
      onRemoveOtherExpense = viewModel::removeUserOtherExpense,
      onUpdateOtherDescription = viewModel::updateUserOtherExpenseDescription,
      onUpdateOtherAmount = viewModel::updateUserOtherExpenseAmount,
      onSubmitExpense = viewModel::submitExpense,
      modifier = modifier
    )
  }
}

@Composable
fun ExpenseDetailScreen(
  uiState: ExpenseDetailUiState,
  user: User,
  onRefresh: () -> Unit,
  onNavigateUp: () -> Unit,
  onUpdateConfirmation: (Boolean) -> Unit,
  onAddOtherExpense: () -> Unit,
  onRemoveOtherExpense: (String) -> Unit,
  onUpdateOtherDescription: (String, String) -> Unit,
  onUpdateOtherAmount: (String, String) -> Unit,
  onSubmitExpense: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    topBar = { FreyzaExpenseDetailAppBar(navigateUp = onNavigateUp) }) { paddingValues ->
    PullToRefreshBox(
      isRefreshing = uiState.expenseReport is UIState.Loading,
      onRefresh = onRefresh,
      modifier = Modifier.padding(paddingValues)
    ) {
      LazyColumn(
        contentPadding = PaddingValues(dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(
          dimensionResource(R.dimen.default_spacing).times(2), Alignment.Top
        ),
        horizontalAlignment = Alignment.Start,
        modifier = modifier
          .fillMaxSize()
          .imePadding()
      ) {
        when (val result = uiState.expenseReport) {
          is UIState.Ready -> {
            if (result.data == null) {
              item("404_text") {
                Text("Expense Report Not Found")
              }
            } else {
              val expense = result.data

              item("expense_header") {
                Column(
                  modifier = Modifier.padding(
                    vertical = dimensionResource(R.dimen.default_spacing)
                  )
                ) {
                  ExpenseDetailHeader(expense = expense)

                  HorizontalDivider(
                    modifier = Modifier.padding(top = dimensionResource(R.dimen.default_spacing)),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                  )
                }
              }

              item("daily_records_heading") {
                Text(
                  text = "Daily Records".uppercase(),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondary
                )
              }

              items(expense.dailyRecords ?: listOf(), key = { "day_${it.date}" }) { record ->
                ExpenseDetailListItem(
                  title = "${DateFormatter.format(record.date, short = true)}, ${record.dayOfWeek}",
                  subtitle = if (record.travelledFrom.isNullOrBlank() || record.travelledTo.isNullOrBlank()) {
                    "No Travel Record"
                  } else {
                    "${record.travelledFrom} ➔ ${record.travelledTo}"
                  },
                  content = record.dayTotal.toCurrencyString(),
                  extraContent = {
                    if (record.hqDa.toDouble() != 0.0) {
                      Text(
                        "DA: ${record.hqDa.toCurrencyString()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    if (record.exHqDa.toDouble() != 0.0) {
                      Text(
                        "Ex-HQ DA: ${record.exHqDa.toCurrencyString()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }

                    Text(
                      "Fare: ${record.fareCharges.toCurrencyString()}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (BuildConfig.DEBUG) {
                      Text(
                        text = "DA [HQ: ${record.hqDa.toCurrencyString()}, Ex-HQ: ${record.exHqDa.toCurrencyString()}] | Fare: ${record.fareCharges.toCurrencyString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth()
                )
              }

              item("other_expenses_heading") {
                Text(
                  text = "Other Expenses".uppercase(),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.padding(top = 8.dp)
                )
              }

              item("fixed_other_expense") {
                ExpenseDetailListItem(
                  title = "1. MOBILE AND INTERNET CHARGES",
                  subtitle = "Included",
                  content = 500.0.toMoney().toCurrencyString(),
                  modifier = Modifier.fillMaxWidth(),
                )
              }

              if (!expense.isVerified) {
                items(uiState.userOtherExpenses, key = { it.id }) { input ->
                  Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(
                          text = "Additional Other Expense",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.secondary
                        )
                        IconButton(onClick = { onRemoveOtherExpense(input.id) }) {
                          Icon(
                            painter = painterResource(R.drawable.close_24px),
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                          )
                        }
                      }
                      OutlinedTextField(
                        value = input.description,
                        onValueChange = { onUpdateOtherDescription(input.id, it) },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                      )
                      OutlinedTextField(
                        value = input.amount,
                        onValueChange = { onUpdateOtherAmount(input.id, it) },
                        label = { Text("Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                      )
                    }
                  }
                }

                item("add_other_expense_button") {
                  FilledTonalButton(
                    onClick = onAddOtherExpense, modifier = Modifier.fillMaxWidth()
                  ) {
                    Text("+ Add Other Expense")
                  }
                }

                item("verification_section") {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    HorizontalDivider(
                      thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfirmation(!uiState.isConfirmed) }) {
                      Checkbox(
                        checked = uiState.isConfirmed, onCheckedChange = null
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = "I confirm all above details are true",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                      )
                    }

                    Button(
                      onClick = onSubmitExpense,
                      enabled = uiState.isConfirmed && !uiState.isSubmitting,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Text(if (uiState.isSubmitting) "Submitting..." else "Submit & Verify Expense")
                    }
                  }
                }
              } else {
                // If verified, display server-loaded other expenses
                items(
                  expense.otherExpenses.filter { it.serialNumber > 1 },
                  key = { "other_${it.serialNumber}" }) { item ->
                  ExpenseDetailListItem(
                    title = "${item.serialNumber}. ${item.description}",
                    content = item.amount.toCurrencyString(),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }

              if (BuildConfig.DEBUG) {
                item("expense_debug") {
                  DebugExpense(expense)
                }
              }
            }
          }

          is UIState.Loading -> {
            item("loading") {
              LoadingIndicator(
                Modifier
                  .fillMaxSize()
                  .padding(dimensionResource(R.dimen.screen_padding)),
                message = "Loading Expense Report"
              )
            }
          }

          is UIState.Error -> {
            item("error_text") {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(dimensionResource(R.dimen.screen_padding).times(2)),
                verticalArrangement = Arrangement.spacedBy(
                  dimensionResource(R.dimen.default_spacing).times(2)
                ),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(result.message ?: "Error Loading Expense Report", textAlign = TextAlign.Center)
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
fun ExpenseDetailHeader(
  expense: ExpenseReportSummary,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.default_spacing))
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = expense.monthYear,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
      )

      androidx.compose.material3.Badge(
        containerColor = if (expense.isVerified) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.tertiaryContainer
      ) {
        Text(if (expense.isVerified) "Verified & Locked" else "Draft")
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = dimensionResource(R.dimen.screen_padding)),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = Modifier
          .weight(3f)
          .padding(end = 16.dp)
      ) {
        Text(
          text = expense.employeeName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = "${expense.hq} | ${expense.designation}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(2f)) {
        Text(
          text = expense.finalExpenseAmount.toCurrencyString(),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = "Travel: ${expense.travelingTotal.toCurrencyString()}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline
        )
        Text(
          text = "Other: ${expense.otherExpensesTotal.toCurrencyString()}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline,
        )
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

@Preview(showBackground = true)
@Composable
private fun ExpenseDetailHeaderPreview() {
  FreyzaEmployeeTheme {
    ExpenseDetailHeader(expense = dummyExpenseReportSummary())
  }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseDetailScreenPreview() {
  FreyzaEmployeeTheme {
    ExpenseDetailScreen(
      uiState = dummyExpenseDetailUiState(),
      user = dummyUserEmployee(),
      onRefresh = {},
      onNavigateUp = {},
      onUpdateConfirmation = {},
      onAddOtherExpense = {},
      onRemoveOtherExpense = {},
      onUpdateOtherDescription = { _, _ -> },
      onUpdateOtherAmount = { _, _ -> },
      onSubmitExpense = {})
  }
}
