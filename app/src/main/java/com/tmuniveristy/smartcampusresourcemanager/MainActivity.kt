// File: MainActivity.kt
package com.tmuniveristy.smartcampusresourcemanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tmuniveristy.smartcampusresourcemanager.navigation.DrawerContent
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen
import com.tmuniveristy.smartcampusresourcemanager.ui.admin.*
import com.tmuniveristy.smartcampusresourcemanager.ui.auth.LoginScreen
import com.tmuniveristy.smartcampusresourcemanager.ui.auth.SignUpScreen
import com.tmuniveristy.smartcampusresourcemanager.ui.dashboard.DashboardScreen
import com.tmuniveristy.smartcampusresourcemanager.ui.dashboard.DashboardViewModel
import com.tmuniveristy.smartcampusresourcemanager.ui.mybookings.MyBookingsScreen
import com.tmuniveristy.smartcampusresourcemanager.ui.resourcedetail.ResourceDetailScreen
import com.tmuniveristy.smartcampusresourcemanager.ui.theme.SmartCampusResourceManagerTheme
import kotlinx.coroutines.launch

enum class UserRole { LOGGED_OUT, USER, ADMIN, LOADING }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartCampusResourceManagerTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var userRole by remember { mutableStateOf(UserRole.LOADING) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val db = Firebase.firestore
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user == null) {
                userRole = UserRole.LOGGED_OUT
            } else {
                db.collection("config").document("user_roles").get()
                    .addOnSuccessListener { document ->
                        val admins = document.get("admins") as? List<String>
                        userRole = if (admins?.contains(user.uid) == true) {
                            UserRole.ADMIN
                        } else {
                            UserRole.USER
                        }
                    }
                    .addOnFailureListener { userRole = UserRole.USER }
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    when (userRole) {
        UserRole.LOADING -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        UserRole.LOGGED_OUT -> AuthApp()
        UserRole.USER -> UserApp()
        UserRole.ADMIN -> AdminApp()
    }
}

@Composable
fun AuthApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screen.LoginScreen.route) {
        composable(Screen.LoginScreen.route) { LoginScreen(navController) }
        composable(Screen.SignUpScreen.route) { SignUpScreen(navController) }
    }
}

@Composable
fun UserApp() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                navController = navController, currentRoute = currentRoute,
                closeDrawer = { scope.launch { drawerState.close() } },
                isUserAdmin = false, onLogout = { Firebase.auth.signOut() }
            )
        }
    ) {
        NavHost(navController = navController, startDestination = Screen.DashboardScreen.route) {
            composable(Screen.DashboardScreen.route) { DashboardScreen(navController, drawerState, viewModel()) }
            composable(Screen.MyBookingsScreen.route) { MyBookingsScreen(navController) }
            composable(
                route = Screen.ResourceDetailScreen.route,
                arguments = listOf(navArgument("resourceId") { type = NavType.StringType })
            ) { ResourceDetailScreen(navController) }
        }
    }
}

@Composable
fun AdminApp() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                navController = navController, currentRoute = currentRoute,
                closeDrawer = { scope.launch { drawerState.close() } },
                isUserAdmin = true, onLogout = { Firebase.auth.signOut() }
            )
        }
    ) {
        NavHost(navController = navController, startDestination = Screen.AdminDashboardScreen.route) {
            // Admin-specific screens
            composable(Screen.AdminDashboardScreen.route) { AdminDashboardScreen(navController) }
            composable(Screen.AdminManageResourcesScreen.route) { AdminManageResourcesScreen(navController) }
            composable(Screen.AdminAllBookingsScreen.route) { AdminAllBookingsScreen(navController) }
            composable(Screen.AdminManageUsersScreen.route) { AdminManageUsersScreen(navController) }

            // --- THIS IS THE MISSING PIECE THAT FIXES THE CRASH ---
            composable(
                route = Screen.AdminAddEditResourceScreen.route,
                arguments = listOf(navArgument("resourceId") { nullable = true; defaultValue = "new" })
            ) { backStackEntry ->
                val resourceId = backStackEntry.arguments?.getString("resourceId")
                AdminAddEditResourceScreen(navController = navController, resourceId = resourceId)
            }
            // --- END OF FIX ---

            // Admins can also access user screens
            composable(Screen.DashboardScreen.route) { DashboardScreen(navController, drawerState, viewModel()) }
            composable(Screen.MyBookingsScreen.route) { MyBookingsScreen(navController) }
            composable(
                route = Screen.ResourceDetailScreen.route,
                arguments = listOf(navArgument("resourceId") { type = NavType.StringType })
            ) { ResourceDetailScreen(navController) }
        }
    }
}