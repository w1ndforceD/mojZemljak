package com.example.mojzemljak.database

import android.util.Log
import android.widget.TextView
import com.google.firebase.firestore.FirebaseFirestore

fun ucitajProizvode(tekst: TextView) {
    FirebaseFirestore.getInstance()
        .collection("proizvod")
        .get()
        .addOnSuccessListener { result ->
            val sb = StringBuilder()
            for (doc in result) {
                sb.append("${doc.id} => ${doc.data}\n")
            }
            tekst.text = sb.toString()
        }
        .addOnFailureListener { e ->
            Log.e("FIRESTORE", "Greska", e)
        }
}