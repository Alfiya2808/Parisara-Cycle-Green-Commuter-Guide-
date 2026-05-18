package com.parisara.cycle.data.remote

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

private const val TAG = "FirebaseSafe"

/** Returns Firestore only if a default FirebaseApp is initialized; null otherwise. */
fun firestoreOrNull(): FirebaseFirestore? = try {
    if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isNotEmpty())
        FirebaseFirestore.getInstance()
    else null
} catch (t: Throwable) {
    Log.w(TAG, "Firestore unavailable: ${t.message}")
    null
}

fun firebaseAuthOrNull(): FirebaseAuth? = try {
    FirebaseAuth.getInstance()
} catch (t: Throwable) {
    Log.w(TAG, "FirebaseAuth unavailable: ${t.message}")
    null
}
