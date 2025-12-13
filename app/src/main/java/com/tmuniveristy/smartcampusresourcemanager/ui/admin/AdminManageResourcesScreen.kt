// File: ui/admin/AdminManageResourcesScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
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
import com.tmuniveristy.smartcampusresourcemanager.ui.dashboard.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminManageResourcesScreen(
    navController: NavController,
    viewModel: AdminViewModel = viewModel()
) {
    val resources by viewModel.allResources.collectAsState()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredResources = resources.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
        it.type.contains(searchQuery, ignoreCase = true) ||
        it.location.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Resources") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                navController.navigate(Screen.AdminAddEditResourceScreen.createRoute(null))
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Resource")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by name, type, or location") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") }
            )

            if (filteredResources.isEmpty()) {
                EmptyState(
                    title = "No Resources Found",
                    message = "No resources match your search query. Try a different term or add a new resource."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredResources, key = { it.id }) { resource ->
                        ResourceManagementCard(
                            resource = resource,
                            onEdit = {
                                navController.navigate(Screen.AdminAddEditResourceScreen.createRoute(resource.id))
                            },
                            onDelete = {
                                viewModel.deleteResource(resource.id) { success ->
                                    val message = if (success) "Resource deleted" else "Failed to delete"
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResourceManagementCard(
    resource: Resource,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = getIconForResourceType(resource.type)),
                contentDescription = resource.type,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(resource.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${resource.location} | Capacity: ${resource.capacity}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalContentColor.current.copy(alpha = 0.7f)
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit")
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete '${resource.name}'?") },
            text = { Text("Are you sure? Deleting this resource will also remove all associated active and past bookings. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Confirm Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun getIconForResourceType(type: String): Int {
    return when (type) {
        "Study Room", "Conference Room", "Practice Room" -> R.drawable.ic_study_room
        "Lab", "Computer Lab" -> R.drawable.ic_lab
        "Equipment", "Projector", "Camera" -> R.drawable.ic_equipment
        else -> R.drawable.ic_default
    }
}