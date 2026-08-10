package co.ke.emun.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    HOME(MainDestinations.HOME, "Home", Icons.Default.Home),
    SEARCH(MainDestinations.SEARCH, "Search", Icons.Default.Search),
    BOOKINGS(MainDestinations.BOOKINGS, "Bookings", Icons.Default.CalendarMonth),
    CHAT(MainDestinations.CHAT_LIST, "Chat", Icons.Default.Chat),
    PROFILE(MainDestinations.PROFILE, "Profile", Icons.Default.Person),
}
