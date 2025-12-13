// File: ui/mybookings/MyBookingsScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.mybookings

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.tmuniveristy.smartcampusresourcemanager.R
import com.tmuniveristy.smartcampusresourcemanager.data.Resource
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    navController: NavController,
    viewModel: MyBookingsViewModel = viewModel()
) {
    val myBookings by viewModel.myBookings.collectAsState()
    val waitlistedResources by viewModel.waitlistedResources.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Bookings & Waitlists") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (myBookings.isEmpty() && waitlistedResources.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("You have no active bookings or waitlists.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (myBookings.isNotEmpty()) {
                    item {
                        Text("Active Bookings", style = MaterialTheme.typography.titleLarge)
                    }
                    items(myBookings) { myBooking ->
                        BookingCard(
                            myBooking = myBooking,
                            viewModel = viewModel,
                            navController = navController
                        )
                    }
                }

                if (waitlistedResources.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("On a Waitlist For", style = MaterialTheme.typography.titleLarge)
                    }
                    items(waitlistedResources) { resource ->
                        WaitlistCard(
                            resource = resource,
                            viewModel = viewModel,
                            navController = navController
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingCard(myBooking: MyBooking, viewModel: MyBookingsViewModel, navController: NavController) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = { navController.navigate(Screen.ResourceDetailScreen.createRoute(myBooking.booking.resourceId)) }
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = getIconForResourceType(myBooking.resourceType)),
                contentDescription = myBooking.resourceType,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(myBooking.booking.resourceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Booked: ${myBooking.booking.bookingTime?.let { formatDate(it) } ?: "..."}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { showDialog = true },
            ) {
                Icon(Icons.Filled.Cancel, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Cancel Booking") },
            text = { Text("Are you sure you want to cancel your booking for '${myBooking.booking.resourceName}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelBooking(myBooking.booking.bookingDocumentId, myBooking.booking.resourceId) { isSuccess ->
                            val message = if (isSuccess) "Booking cancelled." else "Failed to cancel booking."
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Confirm Cancel") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Nevermind") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaitlistCard(resource: Resource, viewModel: MyBookingsViewModel, navController: NavController) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = { navController.navigate(Screen.ResourceDetailScreen.createRoute(resource.id)) }
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = getIconForResourceType(resource.type)),
                contentDescription = resource.type,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(resource.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                val position = resource.waitlist.indexOf(viewModel.userId) + 1
                Text(
                    "Your position: $position of ${resource.waitlist.size}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = { showDialog = true }) {
                Icon(Icons.Filled.ExitToApp, contentDescription = "Leave Waitlist", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Leave Waitlist") },
            text = { Text("Are you sure you want to leave the waitlist for '${resource.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.leaveWaitlist(resource.id) { isSuccess ->
                            val message = if (isSuccess) "Removed from waitlist." else "Failed to leave waitlist."
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                        showDialog = false
                    }
                ) { Text("Yes, Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Stay on List") }
            }
        )
    }
}

private fun formatDate(date: Date): String {
    val formatter = SimpleDateFormat("MMM dd 'at' hh:mm a", Locale.getDefault())
    return formatter.format(date)
}

@Composable
private fun getIconForResourceType(type: String): Int {
    return when (type) {
        "Study Room", "Conference Room", "Practice Room" -> R.drawable.ic_study_room
        "Lab" -> R.drawable.ic_lab
        "Equipment" -> R.drawable.ic_equipment
        else -> R.drawable.ic_default
    }
}