// File: data/Resource.kt
package com.tmuniveristy.smartcampusresourcemanager.data

import com.google.firebase.firestore.DocumentId

data class Resource(
    @DocumentId val id: String = "",
    val name: String = "",
    val type: String = "",
    val capacity: Int = 0,
    val isAvailable: Boolean = true,
    val waitlist: List<String> = emptyList(),

    // ADDED: A URL for a header image
    val imageUrl: String = "",

    // ADDED: A short description for display on cards
    val description: String = "",

    // ADDED: A list of features/amenities
    val features: List<String> = emptyList(),

    // ADDED: A simple text field for location (e.g., "Library, 2nd Floor")
    val location: String = "",

    // ADDED: A list of simple rule strings
    val rules: List<String> = emptyList(),

    // ADDED: A list of searchable tags
    val tags: List<String> = emptyList()
)