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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.accompanist.flowlayout.FlowRow
import com.tmuniveristy.smartcampusresourcemanager.R
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import com.tmuniveristy.smartcampusresourcemanager.data.ResourceWithOccupancy
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen
import com.tmuniveristy.smartcampusresourcemanager.ui.theme.StatusGreen
import com.tmuniveristy.smartcampusresourcemanager.ui.theme.StatusRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*


@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    drawerState: DrawerState,
) {
    val dashboardViewModel: DashboardViewModel = viewModel()

    val visibleResources by dashboardViewModel.visibleResources.collectAsState()
    val selectedTabIndex by dashboardViewModel.selectedTabIndex.collectAsState()
    val isFilterSheetVisible by dashboardViewModel.isFilterSheetVisible.collectAsState()
    val scope = rememberCoroutineScope()

    val nextBooking by dashboardViewModel.nextBooking.collectAsState()
    val popularResources by dashboardViewModel.popularResources.collectAsState()
    val userPendingApprovalBookingsCount by dashboardViewModel.userPendingApprovalBookingsCount.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Campus Resources") },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    // Notification Icon for user's pending/unapproved bookings
                    if (userPendingApprovalBookingsCount > 0) {
                        BadgedBox(
                            badge = { Badge { Text(userPendingApprovalBookingsCount.toString()) } }
                        ) {
                            IconButton(onClick = { navController.navigate(Screen.MyBookingsScreen.route) }) {
                                Icon(Icons.Default.Notifications, contentDescription = "Pending Bookings")
                            }
                        }
                    } else {
                        IconButton(onClick = { navController.navigate(Screen.MyBookingsScreen.route) }) {
                            Icon(Icons.Default.Notifications, contentDescription = "My Bookings")
                        }
                    }

                    IconButton(onClick = { dashboardViewModel.showFilterSheet() }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter")
                    }
                    IconButton(onClick = { navController.navigate(Screen.MyBookingsScreen.route) }) {
                        Icon(Icons.Default.DateRange, contentDescription = "My Bookings")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTabIndex) {
                listOf("Available", "Booked").forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { dashboardViewModel.selectTab(index) },
                        text = { Text(title) }
                    )
                }
            }

            if (visibleResources.isEmpty() && selectedTabIndex == 0) {
                EmptyState(
                    title = "No Available Resources",
                    message = "Try adjusting your filters or check the 'Booked' tab."
                )
            } else if (visibleResources.isEmpty() && selectedTabIndex == 1) {
                EmptyState(
                    title = "No Booked Resources",
                    message = "All resources are currently available."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: Next Booking
                    if (nextBooking != null) {
                        item {
                            NextBookingHeader(booking = nextBooking!!, navController = navController)
                        }
                    }

                    // Section 2: Popular Resources
                    if (popularResources.isNotEmpty()) {
                        item {
                            PopularResourcesSection(
                                popularResources = popularResources,
                                navController = navController
                            )
                        }
                    }

                    // Section 3: Sorting Header
                    item {
                        ListHeaderWithSort(viewModel = dashboardViewModel)
                    }

                    // Section 4: Resource List
                    items(visibleResources, key = { it.resource.id }) { resourceWithOccupancy ->
                        ResourceCard(
                            resourceWithOccupancy = resourceWithOccupancy,
                            navController = navController,
                            modifier = Modifier.animateItemPlacement()
                        )
                    }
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

// --- Reusable Empty State Composable ---
@Composable
fun EmptyState(title: String, message: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}


// --- Dashboard Specific Composables ---

@Composable
fun NextBookingHeader(booking: Booking, navController: NavController) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Your Next Booking", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(booking.resourceName, style = MaterialTheme.typography.titleLarge)
            Text(
                "Time: ${booking.bookingTime?.let { formatDate(it) } ?: "..."}",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { navController.navigate(Screen.MyBookingsScreen.route) }) {
                Text("Manage My Bookings")
            }
        }
    }
}

@Composable
fun PopularResourcesSection(popularResources: List<ResourceWithOccupancy>, navController: NavController) {
    Column {
        Text(
            "Popular Resources",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(popularResources, key = { it.resource.id }) { rwo ->
                PopularResourceCard(resourceWithOccupancy = rwo, navController = navController)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PopularResourceCard(resourceWithOccupancy: ResourceWithOccupancy, navController: NavController) {
    val resource = resourceWithOccupancy.resource
    Card(
        onClick = { navController.navigate(Screen.ResourceDetailScreen.createRoute(resource.id)) },
        modifier = Modifier.width(220.dp)
    ) {
        Column {
            AsyncImage(
                model = resource.imageUrl,
                contentDescription = resource.name,
                modifier = Modifier.height(100.dp).fillMaxWidth(),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.ic_default),
                error = painterResource(id = R.drawable.ic_default)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(resource.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    resource.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ListHeaderWithSort(viewModel: DashboardViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val currentSort by viewModel.sortOption.collectAsState()

    // A map to provide user-friendly names for the enum values
    val sortOptionNames = mapOf(
        SortOption.AVAILABILITY to "Availability",
        SortOption.CAPACITY to "Capacity",
        SortOption.NAME_ASC to "Name (A-Z)",
        SortOption.NAME_DESC to "Name (Z-A)"
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("All Resources", style = MaterialTheme.typography.titleLarge)
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(sortOptionNames[currentSort] ?: "Sort")
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Sort Options")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                sortOptionNames.forEach { (option, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            viewModel.onSortOptionChange(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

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
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = getIconForResourceType(resource.type)),
                contentDescription = resource.type,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = resource.name, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = resource.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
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
    val (color, text) = if (hasAvailability) {
        StatusGreen to "$spotsLeft Spot${if (spotsLeft != 1) "s" else ""} Left"
    } else {
        StatusRed to "Booked"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(85.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(viewModel: DashboardViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val availableTypes by viewModel.availableResourceTypes.collectAsState()
    val selectedTypes by viewModel.selectedResourceTypes.collectAsState()

    Column(modifier = Modifier.padding(16.dp).navigationBarsPadding()) {
        Text(
            "Filter & Search",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.onSearchQueryChange(it) },
            label = { Text("Search name or tag...") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text("Resource Type", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            mainAxisSpacing = 8.dp,
            crossAxisSpacing = 8.dp
        ) {
            availableTypes.forEach { type ->
                val isSelected = selectedTypes.contains(type)
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.onResourceTypeSelectionChange(type, !isSelected) },
                    label = { Text(type) },
                    leadingIcon = if (isSelected) {
                        { Icon(imageVector = Icons.Filled.Done, contentDescription = "Selected") }
                    } else {
                        null
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = { viewModel.hideFilterSheet() },
            modifier = Modifier.align(Alignment.CenterHorizontally).fillMaxWidth()
        ) {
            Text("Show Results")
        }
    }
}

// --- Helper Functions ---

private fun formatDate(date: Date): String {
    val formatter = SimpleDateFormat("EEE, MMM dd 'at' hh:mm a", Locale.getDefault())
    return formatter.format(date)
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