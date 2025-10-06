// File: ui/resourcedetail/ResourceDetailScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.resourcedetail

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(resource.type, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Divider(modifier = Modifier.padding(vertical = 16.dp))

            Text("Features", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            if (resource.features.isEmpty()) {
                Text("No features listed.")
            } else {
                FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp) {
                    resource.features.forEach { feature ->
                        SuggestionChip(onClick = {}, label = { Text(feature) })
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
                            BookingResult.FAILURE_LIMIT_REACHED -> "Booking failed: Limit reached."
                            BookingResult.FAILURE_UNKNOWN -> "Booking failed. Try again."
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        if (result == BookingResult.SUCCESS) navController.popBackStack()
                    }
                },
                onJoinWaitlistClick = {
                    viewModel.joinWaitlist { isSuccess ->
                        val message = if (isSuccess) "Added to waitlist!" else "Failed to join."
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                }
            )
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
            Text(if (resource.isAvailable) "Resource is Online" else "Resource is Blocked")
            Switch(
                checked = resource.isAvailable,
                onCheckedChange = { isChecked -> onSetAvailability(isChecked) }
            )
        }
    }
}

// ActionButton remains the same...
@Composable
fun ActionButton(
    userState: UserState, waitlistCount: Int, onBookClick: () -> Unit, onJoinWaitlistClick: () -> Unit
) {
    Button(
        onClick = {
            when (userState) {
                UserState.CAN_BOOK -> onBookClick()
                UserState.CAN_JOIN_WAITLIST -> onJoinWaitlistClick()
                else -> {}
            }
        },
        enabled = userState == UserState.CAN_BOOK || userState == UserState.CAN_JOIN_WAITLIST,
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        val buttonText = when (userState) {
            UserState.CAN_BOOK -> "Book Now"
            UserState.ON_WAITLIST -> "You are on the waitlist ($waitlistCount)"
            UserState.CAN_JOIN_WAITLIST -> if (waitlistCount > 0) "Join Waitlist ($waitlistCount)" else "Join Waitlist"
            else -> "Currently Unavailable"
        }
        Text(buttonText)
    }
}