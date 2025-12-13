// File: ui/resourcedetail/ResourceDetailScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.resourcedetail

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.accompanist.flowlayout.FlowRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceDetailScreen(
    navController: NavController,
    viewModel: ResourceDetailViewModel = viewModel()
) {
    val resource by viewModel.resource.collectAsState()
    val userState by viewModel.userState.collectAsState()
    val isUserAdmin by viewModel.isUserAdmin.collectAsState() // Collect admin state

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(resource?.name ?: "Loading...") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            if (resource == null) {
                CircularProgressIndicator()
            } else {
                ResourceDetailContent(
                    resource = resource!!,
                    userState = userState,
                    isUserAdmin = isUserAdmin, // Pass admin state down
                    viewModel = viewModel,
                    navController = navController
                )
            }
        }
    }
}

@Composable
fun ResourceDetailContent(
    resource: com.tmuniveristy.smartcampusresourcemanager.data.Resource,
    userState: UserState,
    isUserAdmin: Boolean, // Receive admin state
    viewModel: ResourceDetailViewModel,
    navController: NavController
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AsyncImage(
            model = resource.imageUrl, contentDescription = resource.name,
            modifier = Modifier.fillMaxWidth().height(250.dp), contentScale = ContentScale.Crop
        )

        Column(modifier = Modifier.padding(16.dp)) {
            Text(resource.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Place, contentDescription = "Location", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(resource.location, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(resource.description, style = MaterialTheme.typography.bodyLarge)

            Divider(modifier = Modifier.padding(vertical = 16.dp))

            // --- Section for Features ---
            InfoSection(title = "Features", items = resource.features, icon = Icons.Filled.Star)

            // --- Section for Rules ---
            InfoSection(title = "Rules", items = resource.rules, icon = Icons.Filled.Info)

            // --- Section for Tags ---
            if (resource.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Tags", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp) {
                    resource.tags.forEach { tag ->
                        SuggestionChip(onClick = {}, label = { Text(tag) })
                    }
                }
            }

            // --- NEW: Admin Controls Section ---
            if (isUserAdmin) {
                Divider(modifier = Modifier.padding(vertical = 24.dp))
                AdminControls(
                    resource = resource,
                    onSetAvailability = { isAvailable ->
                        viewModel.setResourceAvailability(isAvailable) { success ->
                            val message = if (success) "Availability updated" else "Update failed"
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }

            // User Action Button
            ActionButton(
                userState = userState,
                waitlistCount = resource.waitlist.size,
                onBookClick = {
                    viewModel.checkRulesAndBookResource { result ->
                        val message = when (result) {
                            BookingResult.SUCCESS -> "Booking successful!"
                            BookingResult.FAILURE_LIMIT_REACHED -> "Booking failed: You have too many active bookings."
                            BookingResult.FAILURE_ALREADY_BOOKED -> "You already have this resource booked."
                            BookingResult.FAILURE_UNKNOWN -> "An unexpected error occurred. Please try again."
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        if (result == BookingResult.SUCCESS) navController.popBackStack()
                    }
                },
                onJoinWaitlistClick = {
                    viewModel.joinWaitlist { isSuccess ->
                        val message = if (isSuccess) "Added to waitlist!" else "Failed to join waitlist."
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                },
                onLeaveWaitlistClick = {
                    viewModel.leaveWaitlist { isSuccess ->
                        val message = if (isSuccess) "Removed from waitlist." else "Failed to leave waitlist."
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
}

@Composable
private fun InfoSection(title: String, items: List<String>, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    if (items.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        items.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(item, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

// --- NEW: Composable for Admin Controls ---
@Composable
fun AdminControls(
    resource: com.tmuniveristy.smartcampusresourcemanager.data.Resource,
    onSetAvailability: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Admin Actions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (resource.isAvailable) "Set resource offline" else "Set resource online")
            Switch(
                checked = resource.isAvailable,
                onCheckedChange = { isChecked -> onSetAvailability(isChecked) }
            )
        }
    }
}

@Composable
fun ActionButton(
    userState: UserState,
    waitlistCount: Int,
    onBookClick: () -> Unit,
    onJoinWaitlistClick: () -> Unit,
    onLeaveWaitlistClick: () -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }

    Button(
        onClick = {
            when (userState) {
                UserState.CAN_BOOK -> onBookClick()
                UserState.CAN_JOIN_WAITLIST -> onJoinWaitlistClick()
                UserState.ON_WAITLIST -> showDialog = true // Show confirmation to leave
                else -> {}
            }
        },
        enabled = userState != UserState.IS_BOOKED && userState != UserState.NOT_AVAILABLE,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = when (userState) {
                UserState.ON_WAITLIST -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.primary
            }
        )
    ) {
        val buttonText = when (userState) {
            UserState.CAN_BOOK -> "Book Now"
            UserState.ON_WAITLIST -> "Leave Waitlist ($waitlistCount)"
            UserState.CAN_JOIN_WAITLIST -> if (waitlistCount > 0) "Join Waitlist ($waitlistCount)" else "Join Waitlist"
            UserState.IS_BOOKED -> "You already have a booking"
            UserState.NOT_AVAILABLE -> "Currently Unavailable"
        }
        Text(buttonText)
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Leave Waitlist") },
            text = { Text("Are you sure you want to be removed from the waitlist?") },
            confirmButton = {
                Button(
                    onClick = {
                        onLeaveWaitlistClick()
                        showDialog = false
                    }
                ) { Text("Yes, Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Stay on list")
                }
            }
        )
    }
}