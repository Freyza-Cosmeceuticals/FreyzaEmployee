package com.freyza.employee.presentation.ui.authenticated.expense.composables

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.freyza.employee.R
import com.freyza.employee.core.util.toCurrencyString
import com.freyza.employee.domain.model.ExpenseReportSummary
import com.freyza.employee.domain.model.dummyExpenseReportSummary
import com.freyza.employee.presentation.ui.theme.FreyzaEmployeeTheme

@Composable
fun ExpenseListCard(
  expense: ExpenseReportSummary?,
  modifier: Modifier = Modifier,
  onClick: () -> Unit = {},
  isLatest: Boolean = false,
) {
  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(size = integerResource(R.integer.rounding_radius).dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = 2.dp,
      color = if (isLatest) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isLatest) 2.dp else 0.dp)
  ) {
    Column(
      modifier = Modifier
        .background(
          if (isLatest) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.05f)
          else Color.Transparent
        )
        .padding(dimensionResource(R.dimen.default_spacing).times(4)),
      verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.default_spacing))
    ) {
      // Month & Verification Status
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (expense != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            if (isLatest) {
              Icon(
                painter = painterResource(R.drawable.today_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
              )
            }
            Text(
              text = if (isLatest) "Latest Expense" else "Expense",
              style = MaterialTheme.typography.labelLarge,
              color = if (isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Normal
            )
          }

          Badge(
            containerColor = if (expense.isVerified) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer
          ) {
            Text(if (expense.isVerified) "Verified & Locked" else "Draft")
          }
        }
      }

      if (expense == null) {
        Text("No Expense Record", style = MaterialTheme.typography.bodyMedium)
        return@Column
      }

      // Title & Final Expense Amount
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

        Text(
          text = expense.finalExpenseAmount.toCurrencyString(),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary
        )
      }

      // Breakdown Details
      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Traveling Total",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = expense.travelingTotal.toCurrencyString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Other Expenses",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = expense.otherExpensesTotal.toCurrencyString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
          )
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseListCardUnverifiedPreview() {
  FreyzaEmployeeTheme {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      ExpenseListCard(
        expense = dummyExpenseReportSummary(isVerified = false, monthYear = "AUGUST 2026"),
        isLatest = true
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseListCardVerifiedPreview() {
  FreyzaEmployeeTheme {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      ExpenseListCard(
        expense = dummyExpenseReportSummary(isVerified = true, monthYear = "JULY 2026"),
        isLatest = false
      )
    }
  }
}
