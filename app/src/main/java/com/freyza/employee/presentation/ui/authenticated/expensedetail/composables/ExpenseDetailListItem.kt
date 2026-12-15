package com.freyza.employee.presentation.ui.authenticated.expensedetail.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.freyza.employee.R
import com.freyza.employee.core.util.toCurrencyString
import com.freyza.employee.core.util.toMoney
import com.freyza.employee.presentation.ui.theme.FreyzaEmployeeTheme

@Composable
fun ExpenseDetailListItem(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  content: String,
  extraContent: (@Composable () -> Unit)? = null,
) {
  var expanded by rememberSaveable { mutableStateOf(false) }
  val expandable = extraContent != null

  val iconRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f, label = "expandIconRotation"
  )

  Card(
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize()
  ) {
    Column {
      ListItem(
        tonalElevation = 2.dp,
        headlineContent = {
          Text(
            text = title, style = MaterialTheme.typography.titleMedium
          )
        },
        supportingContent = {
          subtitle?.let {
            Text(
              text = it,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        },
        trailingContent = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = content,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )

            if (expandable) {
              Icon(
                painter = painterResource(R.drawable.keyboard_arrow_down),
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(iconRotation)
              )
            }
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .then(
            if (expandable) {
              Modifier.clickable(
                role = Role.Button, onClick = { expanded = !expanded })
            } else {
              Modifier
            }
          ),
      )

      AnimatedVisibility(
        visible = expanded && expandable
      ) {
        Column(
          modifier = Modifier.padding(
            start = 16.dp, end = 16.dp, bottom = 12.dp
          ), verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
          )

          extraContent?.invoke()
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseDetailListItemPreview() {
  FreyzaEmployeeTheme {
    ExpenseDetailListItem(
      title = "01 October, Thursday",
      subtitle = "No Travel Record",
      content = "840.75".toMoney().toCurrencyString(),
      extraContent = {
        Text(
          text = "Taxi Fare: ₹800.00",
          style = MaterialTheme.typography.bodyMedium
        )
        Text(
          text = "Hotel Dinner: ₹400.00",
          style = MaterialTheme.typography.bodyMedium
        )
      }
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseDetailListItemExpandablePreview() {
  FreyzaEmployeeTheme {
    ExpenseDetailListItem(
      title = "1. MOBILE AND INTERNET CHARGES",
      subtitle = "Included",
      content = "500.00".toMoney().toCurrencyString()
    )
  }
}
