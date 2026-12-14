package com.example.clima.data

import com.example.clima.model.Visit
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.Normalizer
import java.util.Locale

class VisitRepository {
    private val db = FirebaseFirestore.getInstance()

    fun save(visit: Visit, onResult: (Exception?) -> Unit) {
        db.collection("users").document(visit.uid).collection("visits")
            .add(visit.copy(id = ""))
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { onResult(it) }
    }

    fun hasDuplicatePlace(uid: String, placeName: String, country: String, onResult: (Boolean, Exception?) -> Unit) {
        db.collection("users").document(uid).collection("visits")
            .get()
            .addOnSuccessListener { snapshot ->
                val targetName = normalizePlace(placeName)
                val targetCountry = normalizePlace(country)
                val duplicate = snapshot.documents.any { document ->
                    normalizePlace(document.getString("placeName").orEmpty()) == targetName &&
                        normalizePlace(document.getString("country").orEmpty()) == targetCountry
                }
                onResult(duplicate, null)
            }
            .addOnFailureListener { onResult(false, it) }
    }

    fun observe(uid: String, onVisits: (List<Visit>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration {
        return db.collection("users").document(uid).collection("visits")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                val visits = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(Visit::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.createdAt }
                onVisits(visits)
            }
    }

    fun update(uid: String, visitId: String, status: String, note: String, onResult: (Exception?) -> Unit) {
        db.collection("users").document(uid).collection("visits").document(visitId)
            .update(mapOf("status" to status, "note" to note))
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { onResult(it) }
    }

    private fun normalizePlace(value: String): String = Normalizer
        .normalize(value.trim(), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace("\\s+".toRegex(), " ")
        .lowercase(Locale.ROOT)
}
