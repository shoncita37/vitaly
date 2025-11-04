package com.example.vitaly.Controller;

import androidx.annotation.NonNull;
import com.example.vitaly.models.Alerta; // Asumo que tienes una clase Alerta
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

// Asegúrate de que FirebaseCallback NO tenga 'String message' en onSuccess()
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;

public class AlertaController {

    private final DatabaseReference databaseReference;

    public AlertaController() {
        this.databaseReference = FirebaseDatabase.getInstance().getReference("alertas");
    }

    public void registrarAlerta(Alerta alerta, FirebaseCallback callback) {
        if (alerta == null || alerta.getId() == null || alerta.getId().isEmpty()) {
            callback.onFailure("ID de alerta es obligatorio.");
            return;
        }

        databaseReference.child(alerta.getId()).setValue(alerta)
                .addOnSuccessListener(aVoid -> callback.onSuccess()) // ✅ CORREGIDO: Llamada sin String
                .addOnFailureListener(e -> callback.onFailure("Error al registrar alerta: " + e.getMessage()));
    }

    public void obtenerAlerta(String idAlerta, FirebaseDataCallback<Alerta> callback) {
        if (idAlerta == null || idAlerta.isEmpty()) {
            callback.onFailure("ID de alerta es obligatorio.");
            return;
        }

        databaseReference.child(idAlerta).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    callback.onDataReceived(snapshot.getValue(Alerta.class));
                } else {
                    callback.onFailure("No se encontró la alerta con ID: " + idAlerta);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onFailure("Error al obtener la alerta: " + error.getMessage());
            }
        });
    }

    // Puedes añadir más métodos como actualizarAlerta, eliminarAlerta, etc.
    // Asegúrate de que cualquier llamada a callback.onSuccess() no pase un String.

    public void eliminarAlerta(String idAlerta, FirebaseCallback callback) {
        if (idAlerta == null || idAlerta.isEmpty()) {
            callback.onFailure("ID de alerta es obligatorio para eliminar.");
            return;
        }
        databaseReference.child(idAlerta).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess()) // ✅ CORREGIDO: Llamada sin String
                .addOnFailureListener(e -> callback.onFailure("Error al eliminar alerta: " + e.getMessage()));
    }
}