package com.freyza.employee.presentation.ui.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.freyza.employee.presentation.nav.BottomNavItem
import com.freyza.employee.presentation.nav.NavRoutes
import com.freyza.employee.presentation.nav.navigateToTab
import com.freyza.employee.presentation.ui.theme.FreyzaEmployeeTheme

private const val TAG = "BottomNavBar"
private const val ROUTE_PREFIX = "com.freyza.employee.presentation.nav."

@Composable
fun FreyzaBottomNavBar(navController: NavController, modifier: Modifier = Modifier) {
  val screens = setOf(
    BottomNavItem.Home,
    BottomNavItem.TravelPlan,
    BottomNavItem.DailyReports,
    BottomNavItem.Expenses,
    BottomNavItem.Profile
  )

  val bottomNavRoutes = setOf(
    NavRoutes.Authenticated.Home::class,
    NavRoutes.Authenticated.TravelPlan::class,
    NavRoutes.Authenticated.DailyReports::class,
    NavRoutes.Authenticated.Expenses::class,
    NavRoutes.Authenticated.Profile::class,
    // FIXME: Until I figure out how to make selected work with this
//    NavRoutes.Authenticated.ReportDetail::class,
//    NavRoutes.Authenticated.VisitDetail::class,
  )

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val showBottomBar = bottomNavRoutes.any { route ->
    currentDestination?.hasRoute(route) == true
  }

  // Show the Bottom Bar only if current destination is a bottom bar one (i.e. Authenticated)
  AnimatedVisibility(
    showBottomBar,
    label = "BottomBar",
    enter = slideInVertically(initialOffsetY = { it / 2 }),
    exit = slideOutVertically(targetOffsetY = { it / 2 })
  ) {
    ActualNavBar(screens, navController, currentDestination, modifier)
  }
}

@Composable
private fun ActualNavBar(
  screens: Set<BottomNavItem>,
  navController: NavController,
  currentDestination: NavDestination?,
  modifier: Modifier = Modifier,
) {
  NavigationBar(windowInsets = NavigationBarDefaults.windowInsets, modifier = modifier) {
    screens.forEach { screen ->
      NavigationBarItem(
        label = { Text(screen.label) },
        icon = {
          screen.icon?.let {
            Icon(
              painter = painterResource(it),
              contentDescription = null
            )
          }
        },
        selected = currentDestination?.hierarchy?.any {
          it.hasRoute(screen.route::class)
        } == true,
        onClick = {
          navController.navigateToTab(screen.route)
        },
        colors = NavigationBarItemDefaults.colors(),
      )
    }
  }
}

@Composable
@Preview
private fun FreyzaNavBarPreview() {
  FreyzaEmployeeTheme {
    ActualNavBar(
      setOf(BottomNavItem.Home, BottomNavItem.TravelPlan, BottomNavItem.DailyReports, BottomNavItem.Expenses,
        BottomNavItem.Profile),
      rememberNavController(),
      NavDestination("")
    )
  }
}
