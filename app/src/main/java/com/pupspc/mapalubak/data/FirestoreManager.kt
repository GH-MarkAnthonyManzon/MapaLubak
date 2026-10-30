package com.pupspc.mapalubak.data

import com.google.firebase.firestore.FirebaseFirestore
import com.pupspc.mapalubak.data.model.DetectionRecord
import com.pupspc.mapalubak.data.model.RideRecord
import com.pupspc.mapalubak.data.model.UserRecord
import kotlinx.coroutines.tasks.await

object FirestoreManager {
    private val db = FirebaseFirestore.getInstance()

    suspend fun saveUser(uid: String, userRecord: UserRecord): Boolean {
        return try {
            db.collection("users").document(uid).set(userRecord).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun getUser(uid: String): UserRecord? {
        return try {
            val snapshot = db.collection("users").document(uid).get().await()
            snapshot.toObject(UserRecord::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun saveRide(rideRecord: RideRecord): Boolean {
        return try {
            db.collection("rides").add(rideRecord).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun getDetections(userId: String? = null): List<DetectionRecord> {
        return try {
            val query = if (userId != null) {
                db.collection("detections").whereEqualTo("userId", userId)
            } else {
                db.collection("detections")
            }
            val snapshot = query.get().await()
            snapshot.toObjects(DetectionRecord::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}