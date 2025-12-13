// File: ui/admin/AdminDashboardScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    navController: NavController,
    viewModel: AdminViewModel = viewModel()
) {
    val allResources by viewModel.allResources.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val allActiveBookings by viewModel.allActiveBookings.collectAsState() // This now includes pending bookings
    val pendingBookingsCount by viewModel.pendingBookingsCount.collectAsState()
    val newUsersCount by viewModel.newUsersCount.collectAsState() // This is currently a placeholder

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard") },
                // Provide a button to navigate back to the user-facing dashboard
                navigationIcon = {
                    IconButton(onClick = { navController.navigate(Screen.DashboardScreen.route) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to User View")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StatCard(
                    title = "Total Resources",
                    count = allResources.size.toString(),
                    icon = Icons.Default.Settings,
                    onClick = { navController.navigate(Screen.AdminManageResourcesScreen.route) }
                )
            }
            item {
                StatCard(
                    title = "All Bookings",
                    count = allActiveBookings.size.toString(), // Display total bookings (active, pending, etc.)
                    icon = Icons.Default.Book,
                    onClick = { navController.navigate(Screen.AdminAllBookingsScreen.route) }
                )
            }
            item {
                StatCard(
                    title = "Total Users",
                    count = allUsers.size.toString(),
                    icon = Icons.Default.Group,
                    onClick = { navController.navigate(Screen.AdminManageUsersScreen.route) }
                )
            }
            // NEW: Card for Pending Bookings
            item {
                StatCard(
                    title = "Pending Bookings",
                    count = pendingBookingsCount.toString(),
                    icon = Icons.Default.HourglassEmpty,
                    onClick = { navController.navigate(Screen.AdminAllBookingsScreen.route) } // Redirect to all bookings for now
                )
            }
            // NEW: Card for New Users (placeholder)
            item {
                StatCard(
                    title = "New Users (Today)",
                    count = newUsersCount.toString(), // This is currently 0, needs backend logic
                    icon = Icons.Default.PersonAdd,
                    onClick = { navController.navigate(Screen.AdminManageUsersScreen.route) } // Redirect to manage users
                )
            }
            items(getAdminActions(navController)) { action ->
                AdminActionCard(action = action)
            }
        }
    }
}

@Composable
fun StatCard(title: String, count: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = count, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(text = title, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminActionCard(action: AdminAction) {
    Card(
        onClick = action.onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(action.icon, contentDescription = action.title, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = action.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

data class AdminAction(val title: String, val icon: ImageVector, val onClick: () -> Unit)

fun getAdminActions(navController: NavController): List<AdminAction> {
    return listOf(
        AdminAction("Manage Resources", Icons.Default.Settings) {
            navController.navigate(Screen.AdminManageResourcesScreen.route)
        },
        AdminAction("View Bookings", Icons.AutoMirrored.Filled.ListAlt) {
            navController.navigate(Screen.AdminAllBookingsScreen.route)
        },
        AdminAction("Manage Users", Icons.Default.Group) {
            navController.navigate(Screen.AdminManageUsersScreen.route)
        }
    )
}