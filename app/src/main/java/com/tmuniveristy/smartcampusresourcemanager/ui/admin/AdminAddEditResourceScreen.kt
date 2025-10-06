// File: ui/admin/AdminAddEditResourceScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.tmuniveristy.smartcampusresourcemanager.data.Resource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAddEditResourceScreen(
    navController: NavController,
    resourceId: String?,
    viewModel: AdminViewModel = viewModel()
) {
    val context = LocalContext.current
    val selectedResource by viewModel.selectedResource.collectAsState()

    // Form state variables
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var features by remember { mutableStateOf("") }

    val isEditMode = resourceId != null && resourceId != "new"

    // This effect runs when the screen is first displayed or resourceId changes
    LaunchedEffect(key1 = resourceId) {
        if (resourceId != null) {
            viewModel.getResourceById(resourceId)
        }
    }

    // This effect updates the form fields when the resource data is loaded from Firebase
    LaunchedEffect(key1 = selectedResource) {
        selectedResource?.let {
            name = it.name
            type = it.type
            capacity = it.capacity.toString()
            imageUrl = it.imageUrl
            features = it.features.joinToString(separator = ",")
        }
    }

    // Clean up when leaving the screen
    DisposableEffect(key1 = Unit) {
        onDispose {
            viewModel.clearSelectedResource()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Resource" else "Add Resource") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Resource Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Resource Type") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = capacity,
                onValueChange = { capacity = it.filter { c -> c.isDigit() } },
                label = { Text("Capacity") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = features, onValueChange = { features = it }, label = { Text("Features (comma-separated)") }, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val capacityInt = capacity.toIntOrNull() ?: 0
                    val featuresList = features.split(",").map { it.trim() }.filter { it.isNotEmpty() }

                    val resourceToSave = selectedResource?.copy(
                        name = name,
                        type = type,
                        capacity = capacityInt,
                        imageUrl = imageUrl,
                        features = featuresList
                    ) ?: Resource(
                        id = resourceId ?: "",
                        name = name,
                        type = type,
                        capacity = capacityInt,
                        imageUrl = imageUrl,
                        features = featuresList
                    )

                    viewModel.addOrUpdateResource(resourceToSave) { success ->
                        val message = if (success) "Resource saved!" else "Failed to save."
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        if (success) {
                            navController.popBackStack()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Resource")
            }
        }
    }
}