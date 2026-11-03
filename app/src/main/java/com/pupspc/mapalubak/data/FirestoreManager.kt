package com.pupspc.mapalubak.data

import com.google.firebase.firestore.FirebaseFirestore
import com.pupspc.mapalubak.data.model.DetectionRecord
import com.pupspc.mapalubak.data.model.RideRecord
import com.pupspc.mapalubak.data.model.UserRecord
import kotlinx.coroutines.tasks.await
import java.util.UUID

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

    suspend fun getEmailForUsername(username: String): String? {
        return try {
            // First try lowercase (standard)
            var snapshot = db.collection("users")
                .whereEqualTo("username", username.lowercase())
                .limit(1)
                .get()
                .await()
                
            // Fallback: Try exact match if lowercase fails
            if (snapshot.isEmpty) {
                 snapshot = db.collection("users")
                    .whereEqualTo("username", username)
                    .limit(1)
                    .get()
                    .await()
            }
            
            if (!snapshot.isEmpty) {
                snapshot.documents[0].getString("email")
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun isUsernameTaken(username: String): Boolean {
        return try {
            val snapshot = db.collection("users")
                .whereEqualTo("username", username.lowercase())
                .limit(1)
                .get()
                .await()
            !snapshot.isEmpty
        } catch (e: Exception) {
            e.printStackTrace()
            true // Fail safe: assume taken if error occurs
        }
    }

    suspend fun updateUserPreferences(uid: String, notificationsEnabled: Boolean, dpwhConsent: Boolean): Boolean {
        return try {
            val updates = mapOf(
                "notificationsEnabled" to notificationsEnabled,
                "dpwhConsent" to dpwhConsent
            )
            db.collection("users").document(uid).update(updates).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun updateUserName(uid: String, newName: String): Boolean {
        return try {
            db.collection("users").document(uid).update("fullName", newName).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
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

    suspend fun getUserRides(userId: String): List<RideRecord> {
        return try {
            val snapshot = db.collection("rides")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            val rides = snapshot.toObjects(RideRecord::class.java)
            // Sort locally to avoid needing a Composite Index in Firestore
            rides.sortedByDescending { it.startTime }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun generateShareLink(rideId: String, userId: String): String? {
        return try {
            val token = UUID.randomUUID().toString()
            val shareData = hashMapOf(
                "rideId" to rideId,
                "userId" to userId,
                "token" to token,
                "createdAt" to System.currentTimeMillis()
            )
            db.collection("shared_links").document(token).set(shareData).await()
            "intent://share/$token#Intent;scheme=mapalubak;package=com.pupspc.mapalubak;end"
        } catch (e: Exception) {
            e.printStackTrace()
            null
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

    suspend fun getSharedLinksCount(userId: String): Int {
        return try {
            val snapshot = db.collection("shared_links")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            snapshot.size()
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    suspend fun getSharedLinks(userId: String): List<Map<String, Any>> {
        return try {
            val snapshot = db.collection("shared_links")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.data }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun saveDetectionRecord(record: DetectionRecord): Boolean {
        return try {
            db.collection("detections").add(record).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }


}