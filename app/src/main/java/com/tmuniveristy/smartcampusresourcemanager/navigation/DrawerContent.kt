// File: navigation/DrawerContent.kt
package com.tmuniveristy.smartcampusresourcemanager.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

@Composable
fun DrawerContent(
    navController: NavController,
    currentRoute: String?,
    closeDrawer: () -> Unit,
    isUserAdmin: Boolean,
    onLogout: () -> Unit
) {
    ModalDrawerSheet {
        // Header
        Text(
            "Smart Campus",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp)
        )
        Divider()
        Spacer(modifier = Modifier.height(12.dp))

        // Navigation Item for User Dashboard
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
            label = { Text("Dashboard") },
            selected = currentRoute == Screen.DashboardScreen.route,
            onClick = {
                navController.navigate(Screen.DashboardScreen.route)
                closeDrawer()
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        // Navigation Item for My Bookings
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.DateRange, contentDescription = "My Bookings") },
            label = { Text("My Bookings") },
            selected = currentRoute == Screen.MyBookingsScreen.route,
            onClick = {
                navController.navigate(Screen.MyBookingsScreen.route)
                closeDrawer()
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        Spacer(modifier = Modifier.weight(1f)) // Pushes admin and logout to the bottom

        if (isUserAdmin) {
            Divider(modifier = Modifier.padding(vertical = 12.dp))
            Text(
                "Admin",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Dashboard") },
                label = { Text("Admin Dashboard") },
                selected = currentRoute == Screen.AdminDashboardScreen.route,
                onClick = {
                    navController.navigate(Screen.AdminDashboardScreen.route)
                    closeDrawer()
                },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
            )
        }

        // --- Logout Section ---
        Divider(modifier = Modifier.padding(top = 12.dp))
        NavigationDrawerItem(
            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout") },
            label = { Text("Logout") },
            selected = false,
            onClick = {
                closeDrawer()
                onLogout()
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}