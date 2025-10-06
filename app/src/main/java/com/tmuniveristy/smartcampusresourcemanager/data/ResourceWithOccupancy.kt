// File: data/ResourceWithOccupancy.kt
package com.tmuniveristy.smartcampusresourcemanager.data

// This class combines the static Resource data with its dynamic booking count.
data class ResourceWithOccupancy(
    val resource: Resource,
    val currentBookingCount: Int = 0
) {
    // Calculated property to determine if there are spots available
    val hasAvailability: Boolean
        get() = currentBookingCount < resource.capacity

    // Calculated property for the number of available spots
    val spotsLeft: Int
        get() = resource.capacity - currentBookingCount
}