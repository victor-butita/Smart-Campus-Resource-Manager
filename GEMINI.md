# GEMINI.md

## Project Overview

This is a Kotlin-based Android application called "Smart Campus Resource Manager." It's designed to manage campus resources like study rooms, labs, and equipment. The app uses a full-stack approach with a mobile client and a Firebase backend.

The key features include real-time resource availability, occupancy-based booking, advanced filtering, a waitlist system, and role-based access control for users and administrators.

## Tech Stack & Architecture

*   **Language:** Kotlin
*   **UI Toolkit:** Jetpack Compose
*   **Architecture:** Model-View-ViewModel (MVVM) with `StateFlow` for reactive UI.
*   **Backend & Database:**
    *   **Google Firebase:**
        *   **Firestore:** Real-time NoSQL database.
        *   **Authentication:** Email/password authentication.
*   **Asynchronous Programming:** Kotlin Coroutines and Flows.
*   **Navigation:** Jetpack Navigation Compose.
*   **Image Loading:** Coil.

## Building and Running

### Prerequisites

*   Android Studio (latest stable version)
*   JDK 17 or higher
*   A Google Account with access to the project's Firebase instance.

### Firebase Setup

The project is pre-configured to connect to an existing Firebase project. The `google-services.json` file is already included in the `app/` directory. To run the app, you will need to be added as a collaborator to the Firebase project.

### Running the App

1.  Open the project in Android Studio.
2.  Let Gradle sync and download all dependencies.
3.  Create an Android Virtual Device (AVD) using the Device Manager. The recommended AVD is a Pixel 7/8 Pro with API 34.
4.  Select the AVD from the device dropdown and click the "Run 'app'" button.

## Development Conventions

*   The project follows the MVVM architectural pattern.
*   UI is built using the declarative Jetpack Compose framework.
*   Asynchronous operations are handled with Kotlin Coroutines and Flows.
*   State management is done using `StateFlow`.
*   Dependencies are managed using Gradle with the version catalog (`libs.versions.toml`).
