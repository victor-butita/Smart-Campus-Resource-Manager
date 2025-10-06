// File: navigation/Screen.kt
package com.tmuniveristy.smartcampusresourcemanager.navigation

sealed class Screen(val route: String) {
    // Auth
    object LoginScreen : Screen("login_screen")
    object SignUpScreen : Screen("signup_screen")

    // User
    object DashboardScreen : Screen("dashboard_screen")
    object ResourceDetailScreen : Screen("resource_detail_screen/{resourceId}") {
        fun createRoute(resourceId: String) = "resource_detail_screen/$resourceId"
    }
    object MyBookingsScreen : Screen("my_bookings_screen")
    object AdminAllBookingsScreen : Screen("admin_all_bookings_screen")
    // Admin
    object AdminDashboardScreen : Screen("admin_dashboard_screen")
    object AdminManageResourcesScreen : Screen("admin_manage_resources_screen")
    object AdminManageUsersScreen : Screen("admin_manage_users_screen")
    object AdminAddEditResourceScreen : Screen("admin_add_edit_resource_screen/{resourceId}") {
        fun createRoute(resourceId: String?) = "admin_add_edit_resource_screen/${resourceId ?: "new"}"
    }
}