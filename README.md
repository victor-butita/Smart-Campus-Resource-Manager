# Smart Campus Resource Manager (Kotlin Mobile App Edition)

## 🚀 Project Overview

The Smart Campus Resource Manager is a modern, full-stack Kotlin-based Android application designed to solve common problems in managing campus resources like study rooms, labs, and equipment. The app's "smartness" comes from its real-time capabilities and clever logic to handle booking conflicts, no-shows, and resource hoarding, providing a seamless experience for both students and administrators.

### Core Features:
-   **Real-time Availability:** Browse resources and see their status update instantly across all devices.
-   **Occupancy-Based Booking:** See exactly how many spots are left in a resource, not just if it's "available" or "booked".
-   **Advanced Filtering & Sorting:** Quickly find resources by name, type, and availability.
-   **Waitlist System:** Join a waitlist for a fully booked resource.
-   **Role-Based Access:** A complete separation between a feature-rich user dashboard and a powerful admin control panel.
-   **Admin Management:** Admins can manage users, resources (CRUD), and view all system-wide bookings.

## 🛠️ Tech Stack & Architecture

-   **Language:** **Kotlin** (100%)
-   **UI Toolkit:** **Jetpack Compose** (Modern, declarative UI)
-   **Architecture:** **MVVM** (Model-View-ViewModel) with `StateFlow` for reactive UI state.
-   **Backend & Database:** **Google Firebase**
    -   **Firestore:** Real-time NoSQL database for all application data.
    -   **Authentication:** Secure email/password login and user management.
-   **Asynchronous Programming:** Kotlin Coroutines and Flows for managing background tasks and data streams.
-   **Navigation:** Jetpack Navigation Compose for a single-activity architecture.
-   **Image Loading:** Coil for efficient image loading from URLs.

## 📋 Prerequisites

To build and run this project, you will need:

1.  **Android Studio (Latest Stable Version)** - [Download Here](https://developer.android.com/studio)
2.  **JDK 17 or higher** (usually bundled with Android Studio)
3.  **A Google Account** to access the Firebase project.

## 🔥 Firebase Setup (Crucial Step)

This project is pre-configured to connect to an existing Firebase project. **You do not need to create a new one.**

1.  **Get Access:** Provide your Google account email address to the project owner to be added as a collaborator.
2.  **Accept Invitation:** You will receive an email from Firebase. Click the link to accept the invitation to the `Smart Campus Manager project`.
3.  **Verify:** Log in to the [Firebase Console](https://console.firebase.google.com/) and ensure you can see and access the project. The `google-services.json` file required to connect is already included in the project's `/app` directory.

## ⚙️ Project Setup & Running

1.  **Clone or Unzip:** Clone the repository or unzip the project folder to your local machine.
2.  **Open in Android Studio:**
    -   Launch Android Studio.
    -   Select **"Open"** from the welcome screen.
    -   Navigate to and select the root project folder.
3.  **Gradle Sync:** Android Studio will automatically sync the project and download all necessary dependencies. This may take several minutes.
4.  **Create Emulator:**
    -   Go to **Tools > Device Manager**.
    -   Click **"+ Create device"**.
    -   **Recommended:** A **Pixel 7/8 Pro** running **API 34 (Upside Down Cake)** with **Google Play Services included** (look for the Play Store icon in the system image list).
5.  **Run the App:**
    -   Select your new emulator from the device dropdown menu.
    -   Click the **Run 'app' button (▶)**.

## 🧪 How to Use & Test

### As a Regular User

1.  From the login screen, tap **"Don't have an account? Sign Up"**.
2.  Create a new user account.
3.  Log in with the new credentials.
4.  You will land on the user dashboard. You can now test all user features: browsing, filtering, booking, joining waitlists, and managing your own bookings.

### As an Admin

1.  **Create a user account** as described above.
2.  **Get Your UID:** Go to the Firebase Console -> **Authentication** tab, find your user, and copy the **User UID**.
3.  **Grant Admin Rights:**
    -   Go to the Firebase Console -> **Firestore Database** tab.
    -   Navigate to the collection `config` -> document `user_roles`.
    -   Edit the `admins` array field.
    -   Click **"+ Add value"** and paste your User UID.
    -   Click **Update**.
4.  **Test Admin Access:** **Completely close and restart the app** on the emulator. Log in with your (now admin) account. You will be taken directly to the **Admin Dashboard**. From here you can test all admin features, including navigating back to the user view via the top-left back arrow.

## 🐛 Troubleshooting

-   **App is frozen or has no internet:** This is a common emulator issue. In the **Device Manager**, find your emulator, click the three-dot menu, and select **"Cold Boot Now"**.
-   **Build Errors after opening:** Try **File > Sync Project with Gradle Files**. If issues persist, try **File > Invalidate Caches...** and select "Invalidate and Restart".