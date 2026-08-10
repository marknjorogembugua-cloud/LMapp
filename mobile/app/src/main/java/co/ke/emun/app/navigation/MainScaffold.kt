package co.ke.emun.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import co.ke.emun.feature.booking.presentation.BookingListScreen
import co.ke.emun.feature.booking.presentation.BookingDetailScreen
import co.ke.emun.feature.booking.presentation.BookingCreateScreen
import co.ke.emun.feature.chat.presentation.ChatListScreen
import co.ke.emun.feature.chat.presentation.ChatThreadScreen
import co.ke.emun.feature.favorites.presentation.FavoritesScreen
import co.ke.emun.feature.home.presentation.HomeScreen
import co.ke.emun.feature.map.presentation.MapScreen
import co.ke.emun.feature.notifications.presentation.NotificationsScreen
import co.ke.emun.feature.onboardingworker.presentation.WorkerOnboardingScreen
import co.ke.emun.feature.payments.presentation.PaymentScreen
import co.ke.emun.feature.profilecustomer.presentation.CustomerProfileScreen
import co.ke.emun.feature.profileworker.presentation.WorkerProfileEditScreen
import co.ke.emun.feature.profileworker.presentation.WorkerProfileScreen
import co.ke.emun.feature.reviews.presentation.SubmitReviewScreen
import co.ke.emun.feature.search.presentation.SearchScreen

@Composable
fun MainScaffold(
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination
            NavigationBar {
                BottomNavItem.entries.forEach { item ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MainDestinations.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(MainDestinations.HOME) {
                HomeScreen(
                    onWorkerClick = { workerId -> navController.navigate(MainDestinations.workerDetail(workerId)) },
                    onSeeAllCategories = { navController.navigate(MainDestinations.SEARCH) },
                    onEmergencyClick = { navController.navigate(MainDestinations.SEARCH) },
                )
            }

            composable(MainDestinations.SEARCH) {
                SearchScreen(
                    onWorkerClick = { workerId -> navController.navigate(MainDestinations.workerDetail(workerId)) },
                    onMapClick = { navController.navigate(MainDestinations.MAP) },
                )
            }

            composable(MainDestinations.MAP) {
                MapScreen(
                    onWorkerClick = { workerId -> navController.navigate(MainDestinations.workerDetail(workerId)) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MainDestinations.BOOKINGS) {
                BookingListScreen(
                    onBookingClick = { bookingId -> navController.navigate(MainDestinations.bookingDetail(bookingId)) },
                )
            }

            composable(
                route = MainDestinations.BOOKING_DETAIL,
                arguments = listOf(navArgument("bookingId") { type = NavType.StringType }),
            ) {
                BookingDetailScreen(
                    onBack = { navController.popBackStack() },
                    onChat = { conversationId -> navController.navigate(MainDestinations.chatThread(conversationId)) },
                    onReview = { bookingId -> navController.navigate(MainDestinations.submitReview(bookingId)) },
                    onPay = { bookingId -> navController.navigate(MainDestinations.payment(bookingId)) },
                )
            }

            composable(
                route = MainDestinations.BOOKING_CREATE,
                arguments = listOf(navArgument("workerId") { type = NavType.StringType }),
            ) {
                BookingCreateScreen(
                    onBookingCreated = { bookingId ->
                        navController.navigate(MainDestinations.bookingDetail(bookingId)) {
                            popUpTo(MainDestinations.HOME)
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MainDestinations.CHAT_LIST) {
                ChatListScreen(
                    onConversationClick = { conversationId -> navController.navigate(MainDestinations.chatThread(conversationId)) },
                )
            }

            composable(
                route = MainDestinations.CHAT_THREAD,
                arguments = listOf(navArgument("conversationId") { type = NavType.StringType }),
            ) {
                ChatThreadScreen(onBack = { navController.popBackStack() })
            }

            composable(MainDestinations.PROFILE) {
                // Role-branching happens inside CustomerProfileScreen/WorkerProfileScreen's
                // shared entry point — see feature/profilecustomer & feature/profileworker.
                CustomerProfileScreen(
                    onSignOut = onSignOut,
                    onEditProfile = { navController.navigate(MainDestinations.EDIT_CUSTOMER_PROFILE) },
                    onFavorites = { navController.navigate(MainDestinations.FAVORITES) },
                    onNotifications = { navController.navigate(MainDestinations.NOTIFICATIONS) },
                    onWorkerProfile = { navController.navigate(MainDestinations.WORKER_ONBOARDING) },
                )
            }

            composable(MainDestinations.EDIT_CUSTOMER_PROFILE) {
                co.ke.emun.feature.profilecustomer.presentation.CustomerProfileEditScreen(
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MainDestinations.EDIT_WORKER_PROFILE) {
                WorkerProfileEditScreen(onBack = { navController.popBackStack() })
            }

            composable(MainDestinations.WORKER_ONBOARDING) {
                WorkerOnboardingScreen(
                    onBack = { navController.popBackStack() },
                    onEditProfile = { navController.navigate(MainDestinations.EDIT_WORKER_PROFILE) },
                )
            }

            composable(MainDestinations.FAVORITES) {
                FavoritesScreen(
                    onWorkerClick = { workerId -> navController.navigate(MainDestinations.workerDetail(workerId)) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(MainDestinations.NOTIFICATIONS) {
                NotificationsScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = MainDestinations.WORKER_DETAIL,
                arguments = listOf(navArgument("workerId") { type = NavType.StringType }),
            ) {
                WorkerProfileScreen(
                    onBack = { navController.popBackStack() },
                    onBook = { workerId -> navController.navigate(MainDestinations.bookingCreate(workerId)) },
                )
            }

            composable(
                route = MainDestinations.SUBMIT_REVIEW,
                arguments = listOf(navArgument("bookingId") { type = NavType.StringType }),
            ) {
                SubmitReviewScreen(onSubmitted = { navController.popBackStack() })
            }

            composable(
                route = MainDestinations.PAYMENT,
                arguments = listOf(navArgument("bookingId") { type = NavType.StringType }),
            ) {
                PaymentScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
