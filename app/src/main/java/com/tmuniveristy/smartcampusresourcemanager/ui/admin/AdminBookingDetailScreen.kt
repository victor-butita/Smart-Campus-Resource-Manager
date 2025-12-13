package com.tmuniveristy.smartcampusresourcemanager.ui.admin

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBookingDetailScreen(
    navController: NavController,
    bookingId: String?,
    viewModel: AdminViewModel = viewModel()
) {
    val context = LocalContext.current
    val booking by viewModel.selectedBooking.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // State for reschedule dialog
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<Date?>(null) }
    var selectedTime by remember { mutableStateOf<Date?>(null) }

    LaunchedEffect(bookingId) {
        bookingId?.let { viewModel.fetchBookingById(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(booking?.resourceName ?: "Booking Details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (booking == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Booking not found.")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BookingInfoRow(label = "Resource Name", value = booking!!.resourceName)
                BookingInfoRow(label = "User ID", value = booking!!.userId)
                BookingInfoRow(label = "User Email", value = booking!!.userEmail)
                BookingInfoRow(
                    label = "Booked Time",
                    value = booking!!.bookingTime?.let { formatDate(it) } ?: "N/A"
                )
                BookingInfoRow(
                    label = "Requested Start",
                    value = booking!!.requestedStartTime?.let { formatDate(it) } ?: "N/A"
                )
                BookingInfoRow(
                    label = "Requested End",
                    value = booking!!.requestedEndTime?.let { formatDate(it) } ?: "N/A"
                )
                BookingInfoRow(label = "Current Status", value = booking!!.status.uppercase())
                BookingInfoRow(label = "Approval Status", value = booking!!.approvalStatus.uppercase())
                BookingInfoRow(label = "Admin Notes", value = booking!!.adminNotes.ifEmpty { "None" })

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Button(
                        onClick = { showRescheduleDialog = true },
                        enabled = booking!!.status == "active" || booking!!.status == "pending"
                    ) { Text("Reschedule") }
                    Button(
                        onClick = {
                            val newStatus = if (booking!!.approvalStatus == "approved") "pending" else "approved"
                            viewModel.updateBookingApprovalStatus(booking!!.bookingDocumentId, newStatus) { success ->
                                Toast.makeText(context, if (success) "Status updated to $newStatus" else "Failed to update status", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = booking!!.status == "pending" || booking!!.status == "approved"
                    ) { Text(if (booking!!.approvalStatus == "approved") "Unapprove" else "Approve") }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.deleteBooking(booking!!.bookingDocumentId) { success ->
                            if (success) {
                                Toast.makeText(context, "Booking deleted", Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            } else {
                                Toast.makeText(context, "Failed to delete booking", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Booking") }
            }

            if (showRescheduleDialog) {
                booking?.let {
                    RescheduleBookingDialog(
                        booking = it,
                        onDismiss = { showRescheduleDialog = false },
                        onConfirmReschedule = { newStartTime, newEndTime ->
                            viewModel.rescheduleBooking(it.bookingDocumentId, newStartTime, newEndTime) { success ->
                                Toast.makeText(context, if (success) "Booking rescheduled" else "Failed to reschedule", Toast.LENGTH_SHORT).show()
                                showRescheduleDialog = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BookingInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label + ":", fontWeight = FontWeight.Bold)
        Text(value)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RescheduleBookingDialog(
    booking: Booking,
    onDismiss: () -> Unit,
    onConfirmReschedule: (Date, Date) -> Unit
) {
    val context = LocalContext.current
    var newStartDate by remember { mutableStateOf(booking.requestedStartTime ?: Date()) }
    var newEndDate by remember { mutableStateOf(booking.requestedEndTime ?: Date()) }
    var newStartHour by remember { mutableStateOf(Calendar.getInstance().apply { time = newStartDate }.get(Calendar.HOUR_OF_DAY)) }
    var newStartMinute by remember { mutableStateOf(Calendar.getInstance().apply { time = newStartDate }.get(Calendar.MINUTE)) }
    var newEndHour by remember { mutableStateOf(Calendar.getInstance().apply { time = newEndDate }.get(Calendar.HOUR_OF_DAY)) }
    var newEndMinute by remember { mutableStateOf(Calendar.getInstance().apply { time = newEndDate }.get(Calendar.MINUTE)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reschedule Booking") },
        text = {
            Column {
                // Date picker
                Text("Select New Date")
                // Implement a date picker here (e.g., using Android DatePickerDialog or a custom Compose picker)
                // For simplicity, let's just show text for now
                Text(formatDate(newStartDate), modifier = Modifier.clickable {
                    // TODO: Show DatePicker
                    Toast.makeText(context, "Date picker not implemented yet", Toast.LENGTH_SHORT).show()
                })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Select New Start Time")
                // Time picker for start time
                // TODO: Implement TimePicker
                Text("$newStartHour:$newStartMinute", modifier = Modifier.clickable {
                    Toast.makeText(context, "Time picker not implemented yet", Toast.LENGTH_SHORT).show()
                })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Select New End Time")
                // Time picker for end time
                // TODO: Implement TimePicker
                Text("$newEndHour:$newEndMinute", modifier = Modifier.clickable {
                    Toast.makeText(context, "Time picker not implemented yet", Toast.LENGTH_SHORT).show()
                })
            }
        },
        confirmButton = {
            Button(onClick = {
                val calendar = Calendar.getInstance()
                calendar.time = newStartDate
                calendar.set(Calendar.HOUR_OF_DAY, newStartHour)
                calendar.set(Calendar.MINUTE, newStartMinute)
                val finalStartTime = calendar.time

                calendar.time = newEndDate
                calendar.set(Calendar.HOUR_OF_DAY, newEndHour)
                calendar.set(Calendar.MINUTE, newEndMinute)
                val finalEndTime = calendar.time

                onConfirmReschedule(finalStartTime, finalEndTime)
            }) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatDate(date: Date): String {
    val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
    return formatter.format(date)
}
