// File: ui/dashboard/DashboardScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.google.accompanist.flowlayout.FlowRow
import com.tmuniveristy.smartcampusresourcemanager.R
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import com.tmuniveristy.smartcampusresourcemanager.data.ResourceWithOccupancy
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen
import com.tmuniveristy.smartcampusresourcemanager.ui.theme.StatusGreen
import com.tmuniveristy.smartcampusresourcemanager.ui.theme.StatusRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    drawerState: DrawerState,
    dashboardViewModel: DashboardViewModel = viewModel()
) {
    val visibleResources by dashboardViewModel.visibleResources.collectAsState()
    val selectedTabIndex by dashboardViewModel.selectedTabIndex.collectAsState()
    val isFilterSheetVisible by dashboardViewModel.isFilterSheetVisible.collectAsState()
    val scope = rememberCoroutineScope()

    // Collect new states
    val nextBooking by dashboardViewModel.nextBooking.collectAsState()
    val popularResources by dashboardViewModel.popularResources.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Campus Resources") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { dashboardViewModel.showFilterSheet() }) { Icon(Icons.Filled.FilterList, "Filter") }
                    IconButton(onClick = { navController.navigate(Screen.MyBookingsScreen.route) }) { Icon(Icons.Filled.DateRange, "My Bookings") }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            ResourceTabs(
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { index -> dashboardViewModel.selectTab(index) }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 16.dp),
            ) {
                // ITEM 1: Next Booking Header
                item {
                    NextBookingHeader(booking = nextBooking, navController = navController)
                }

                // ITEM 2: Popular Resources Section
                item {
                    PopularResourcesSection(
                        popularResources = popularResources,
                        navController = navController
                    )
                }

                // ITEM 3: Sorting and Main List Header
                item {
                    ListHeaderWithSort(viewModel = dashboardViewModel)
                }

                // ITEM 4: The Main Resource List
                items(visibleResources) { resourceWithOccupancy ->
                    ResourceCard(
                        resourceWithOccupancy = resourceWithOccupancy,
                        navController = navController,
                        modifier = Modifier.padding(horizontal = 16.dp) // Add padding to list items
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (isFilterSheetVisible) {
        ModalBottomSheet(onDismissRequest = { dashboardViewModel.hideFilterSheet() }) {
            FilterPanel(viewModel = dashboardViewModel)
        }
    }
}

// --- NEW COMPOSABLES FOR THE INTELLIGENT DASHBOARD ---

@Composable
fun NextBookingHeader(booking: Booking?, navController: NavController) {
    if (booking != null) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            elevation = CardDefaults.cardElevation(4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Your Next Booking", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(booking.resourceName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Time: ${booking.bookingTime?.let { formatDate(it) } ?: "..."}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate(Screen.MyBookingsScreen.route) }) {
                    Text("View My Bookings")
                }
            }
        }
    }
}

@Composable
fun PopularResourcesSection(popularResources: List<ResourceWithOccupancy>, navController: NavController) {
    if (popularResources.isNotEmpty()) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                "Popular Resources",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(popularResources) { rwo ->
                    PopularResourceCard(resourceWithOccupancy = rwo, navController = navController)
                }
            }
        }
    }
}

@Composable
fun PopularResourceCard(resourceWithOccupancy: ResourceWithOccupancy, navController: NavController) {
    val resource = resourceWithOccupancy.resource
    Card(
        onClick = { navController.navigate(Screen.ResourceDetailScreen.createRoute(resource.id)) },
        modifier = Modifier.width(200.dp)
    ) {
        Column {
            // Your image loading composable
            // AsyncImage(...)
            Column(modifier = Modifier.padding(12.dp)) {
                Text(resource.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, fontWeight = FontWeight.Bold)
                Text(resource.type, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun ListHeaderWithSort(viewModel: DashboardViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val currentSort by viewModel.sortOption.collectAsState()

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("All Resources", style = MaterialTheme.typography.titleLarge)
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(currentSort.name.lowercase().replaceFirstChar { it.titlecase() })
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Sort")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                SortOption.values().forEach { sortOption ->
                    DropdownMenuItem(
                        text = { Text(sortOption.name.lowercase().replaceFirstChar { it.titlecase() }) },
                        onClick = {
                            viewModel.onSortOptionChange(sortOption)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}


// --- UPDATED AND EXISTING COMPOSABLES ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceCard(
    resourceWithOccupancy: ResourceWithOccupancy,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val resource = resourceWithOccupancy.resource
    Card(
        onClick = { navController.navigate(Screen.ResourceDetailScreen.createRoute(resource.id)) },
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(id = getIconForResourceType(resource.type)), contentDescription = resource.type, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = resource.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = "Total Capacity: ${resource.capacity}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
            Spacer(modifier = Modifier.width(16.dp))
            StatusIndicator(
                hasAvailability = resourceWithOccupancy.hasAvailability,
                spotsLeft = resourceWithOccupancy.spotsLeft
            )
        }
    }
}

@Composable
fun StatusIndicator(hasAvailability: Boolean, spotsLeft: Int) {
    val (indicatorColor, statusText) = if (hasAvailability) {
        Pair(StatusGreen, "$spotsLeft Spot${if (spotsLeft > 1) "s" else ""} Left")
    } else {
        Pair(StatusRed, "Fully Booked")
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(80.dp)) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(indicatorColor))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = statusText, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

private fun formatDate(date: Date): String {
    val formatter = SimpleDateFormat("MMM dd 'at' hh:mm a", Locale.getDefault())
    return formatter.format(date)
}


// FilterPanel, ResourceTabs, getIconForResourceType remain unchanged...
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(viewModel: DashboardViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val availableTypes by viewModel.availableResourceTypes.collectAsState()
    val selectedTypes by viewModel.selectedResourceTypes.collectAsState()
    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Text("Filter Resources", style = MaterialTheme.typography.titleLarge, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
        OutlinedTextField(value = searchQuery, onValueChange = { viewModel.onSearchQueryChange(it) }, label = { Text("Search by name...") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))
        Text("Resource Type", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(modifier = Modifier.fillMaxWidth(), mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp) {
            availableTypes.forEach { type ->
                val isSelected = selectedTypes.contains(type)
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.onResourceTypeSelectionChange(type, !isSelected) },
                    label = { Text(type) },
                    leadingIcon = if (isSelected) { { Icon(imageVector = Icons.Filled.Done, contentDescription = "Selected", modifier = Modifier.size(FilterChipDefaults.IconSize)) } } else { null }
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = { viewModel.hideFilterSheet() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Apply Filters")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ResourceTabs(selectedTabIndex: Int, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("Available", "Booked")
    TabRow(selectedTabIndex = selectedTabIndex) {
        tabs.forEachIndexed { index, title ->
            Tab(selected = selectedTabIndex == index, onClick = { onTabSelected(index) }, text = { Text(text = title) })
        }
    }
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