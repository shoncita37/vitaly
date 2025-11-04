package com.example.vitaly.Controller;

import androidx.annotation.NonNull;
import com.example.vitaly.models.Abuelo;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.StorageException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;

public class AbueloController {

    private final DatabaseReference databaseReference;
    private final FirebaseStorage storage;
    private ValueEventListener abueloRealtimeListener;
    private DatabaseReference abueloListenerRef;

    public AbueloController() {
        this.databaseReference = FirebaseDatabase.getInstance().getReference("abuelos");
        this.storage = FirebaseStorage.getInstance();
    }

    public void agregarActualizarAbuelo(Abuelo abuelo, FirebaseCallback callback) {
        if (abuelo == null || abuelo.getRut() == null || abuelo.getRut().isEmpty()) {
            callback.onFailure("El RUT del abuelo es obligatorio.");
            return;
        }
        databaseReference.child(abuelo.getRut()).setValue(abuelo)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error: " + e.getMessage()));
    }

    public void obtenerAbuelo(String rutAbuelo, FirebaseDataCallback<Abuelo> callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            callback.onFailure("RUT abuelo es obligatorio.");
            return;
        }
        databaseReference.child(rutAbuelo).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    callback.onDataReceived(snapshot.getValue(Abuelo.class));
                } else {
                    callback.onFailure("No se encontró el abuelo con RUT: " + rutAbuelo);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onFailure("Error al obtener al abuelo: " + error.getMessage());
            }
        });
    }

    public void actualizarDatosBasicos(String rutAbuelo, String nombre, String apellido, Integer edad, String enfermedades, FirebaseCallback callback) { // Asegurarse de usar Integer
        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            callback.onFailure("RUT del abuelo es obligatorio.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("nombre", nombre);
        updates.put("apellido", apellido);
        updates.put("edad", edad);
        updates.put("enfermedades", enfermedades);
        databaseReference.child(rutAbuelo).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al actualizar: " + e.getMessage()));
    }

    public void eliminarAbuelo(String rutAbuelo, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            callback.onFailure("RUT del abuelo nulo para eliminar.");
            return;
        }
        StorageReference fotoRef = storage.getReference("fotos_perfil/abuelos").child(rutAbuelo + ".jpg");
        fotoRef.delete()
                .addOnSuccessListener(aVoid -> eliminarAbueloDeDB(rutAbuelo, callback))
                .addOnFailureListener(e -> {
                    if (e instanceof StorageException && ((StorageException) e).getErrorCode() == StorageException.ERROR_OBJECT_NOT_FOUND) {
                        eliminarAbueloDeDB(rutAbuelo, callback);
                    } else {
                        callback.onFailure("Error al eliminar foto del abuelo: " + e.getMessage());
                    }
                });
    }

    private void eliminarAbueloDeDB(String rutAbuelo, FirebaseCallback callback){
        databaseReference.child(rutAbuelo).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al eliminar datos del abuelo: " + e.getMessage()));
    }

    public void asignarFamiliarAAbuelo(String rutAbuelo, String uidFamiliar, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty() || uidFamiliar == null || uidFamiliar.isEmpty()) {
            callback.onFailure("RUT del abuelo y UID del familiar son obligatorios.");
            return;
        }
        databaseReference.child(rutAbuelo).child("familiaresAsignados").child(uidFamiliar).setValue(true)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al asignar familiar: " + e.getMessage()));
    }

    public void desasignarFamiliarDeAbuelo(String rutAbuelo, String uidFamiliar, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty() || uidFamiliar == null || uidFamiliar.isEmpty()) {
            callback.onFailure("RUT del abuelo y UID del familiar son obligatorios.");
            return;
        }
        databaseReference.child(rutAbuelo).child("familiaresAsignados").child(uidFamiliar).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al desasignar familiar: " + e.getMessage()));
    }

    public void asignarCuidadorAAbuelo(String rutAbuelo, String uidCuidador, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty() || uidCuidador == null || uidCuidador.isEmpty()) {
            callback.onFailure("RUT del abuelo y UID del cuidador son obligatorios.");
            return;
        }
        databaseReference.child(rutAbuelo).child("cuidadoresAsignados").child(uidCuidador).setValue(true)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al asignar cuidador: " + e.getMessage()));
    }

    public void desasignarCuidadorDeAbuelo(String rutAbuelo, String uidCuidador, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty() || uidCuidador == null || uidCuidador.isEmpty()) {
            callback.onFailure("RUT del abuelo y UID del cuidador son obligatorios.");
            return;
        }
        databaseReference.child(rutAbuelo).child("cuidadoresAsignados").child(uidCuidador).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al desasignar cuidador: " + e.getMessage()));
    }

    public void actualizarSensores(String rutAbuelo, Double temperatura, Double oxigeno, Double ruido, Boolean caidas, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            callback.onFailure("RUT del abuelo es obligatorio para actualizar sensores.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("temperatura", temperatura);
        updates.put("oxigeno", oxigeno);
        updates.put("ruido", ruido);
        updates.put("caidas", caidas);
        databaseReference.child(rutAbuelo).child("sensores").updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al actualizar sensores: " + e.getMessage()));
    }

    public void escucharCambiosAbuelo(String rutAbuelo, final FirebaseDataCallback<Abuelo> callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            callback.onFailure("RUT abuelo es obligatorio para escuchar cambios.");
            return;
        }
        detenerEscuchaDeCambios();

        abueloListenerRef = databaseReference.child(rutAbuelo);
        abueloRealtimeListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    callback.onDataReceived(snapshot.getValue(Abuelo.class));
                } else {
                    callback.onFailure("El abuelo con RUT: " + rutAbuelo + " ya no existe.");
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onFailure("Error en la escucha de cambios del abuelo: " + error.getMessage());
            }
        };
        abueloListenerRef.addValueEventListener(abueloRealtimeListener);
    }

    public void detenerEscuchaDeCambios() {
        if (abueloListenerRef != null && abueloRealtimeListener != null) {
            abueloListenerRef.removeEventListener(abueloRealtimeListener);
            abueloListenerRef = null;
            abueloRealtimeListener = null;
        }
    }

    public DatabaseReference getAbueloRef(String rutAbuelo) {
        return databaseReference.child(rutAbuelo);
    }

    // ✅ NUEVO MÉTODO: Actualizar solo el campo estadoAnimoActual
    public void actualizarEstadoAnimoActual(String rutAbuelo, String estado, FirebaseCallback callback) {
        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            callback.onFailure("RUT del abuelo es obligatorio para actualizar estado de ánimo.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("estadoAnimoActual", estado);
        databaseReference.child(rutAbuelo).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al actualizar estado de ánimo: " + e.getMessage()));
    }
}