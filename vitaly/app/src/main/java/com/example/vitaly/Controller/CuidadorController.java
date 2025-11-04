package com.example.vitaly.Controller;

import android.net.Uri;
import androidx.annotation.NonNull;

import com.example.vitaly.models.Abuelo;
import com.example.vitaly.models.Cuidador; // Asegúrate de que este modelo NO tenga el campo 'fcmToken'
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageException;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap; // Importar HashMap

import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;

public class CuidadorController {

    private final DatabaseReference databaseReference;
    private final StorageReference storageReference;

    public CuidadorController() {
        databaseReference = FirebaseDatabase.getInstance().getReference("cuidadores");
        storageReference = FirebaseStorage.getInstance().getReference("fotos_perfil/cuidadores");
    }

    public void registrarCuidadorConFoto(Cuidador cuidador, Uri fotoUri, FirebaseCallback callback) {
        if (cuidador == null || cuidador.getRut() == null || cuidador.getRut().isEmpty()) {
            callback.onFailure("Datos del cuidador incompletos o RUT nulo.");
            return;
        }

        if (fotoUri != null) {
            StorageReference fotoRef = storageReference.child(cuidador.getRut() + ".jpg");
            fotoRef.putFile(fotoUri)
                    .addOnSuccessListener(taskSnapshot -> fotoRef.getDownloadUrl()
                            .addOnSuccessListener(uri -> {
                                cuidador.setFotoUrl(uri.toString());
                                databaseReference.child(cuidador.getRut()).setValue(cuidador)
                                        .addOnSuccessListener(aVoid -> callback.onSuccess())
                                        .addOnFailureListener(e -> callback.onFailure("Error al guardar cuidador: " + e.getMessage()));
                            })
                            .addOnFailureListener(e -> callback.onFailure("Error al obtener URL de la foto: " + e.getMessage()))
                    )
                    .addOnFailureListener(e -> callback.onFailure("Error al subir la foto: " + e.getMessage()));
        } else {
            if(cuidador.getFotoUrl() == null || cuidador.getFotoUrl().isEmpty()){
                cuidador.setFotoUrl("android.resource://com.example.vitaly/drawable/default_cuidador");
            }
            databaseReference.child(cuidador.getRut()).setValue(cuidador)
                    .addOnSuccessListener(aVoid -> callback.onSuccess())
                    .addOnFailureListener(e -> callback.onFailure("Error al guardar cuidador: " + e.getMessage()));
        }
    }

    public void eliminarCuidadorCompleto(String rutCuidador, FirebaseCallback callback) {
        if (rutCuidador == null || rutCuidador.isEmpty()) {
            callback.onFailure("RUT del cuidador nulo para eliminar.");
            return;
        }
        storageReference.child(rutCuidador + ".jpg").delete()
                .addOnSuccessListener(aVoid -> eliminarDatosCuidadorDB(rutCuidador, callback))
                .addOnFailureListener(e -> {
                    if (e instanceof StorageException && ((StorageException) e).getErrorCode() == StorageException.ERROR_OBJECT_NOT_FOUND) {
                        eliminarDatosCuidadorDB(rutCuidador, callback);
                    } else {
                        callback.onFailure("Error al eliminar foto del cuidador: " + e.getMessage());
                    }
                });
    }

    private void eliminarDatosCuidadorDB(String rutCuidador, FirebaseCallback callback) {
        databaseReference.child(rutCuidador).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al eliminar datos del cuidador: " + e.getMessage()));
    }

    public void obtenerCuidador(String rutCuidador, FirebaseDataCallback<Cuidador> callback) {
        if (rutCuidador == null || rutCuidador.isEmpty()) {
            callback.onFailure("RUT del cuidador nulo para obtener.");
            return;
        }
        databaseReference.child(rutCuidador).get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists()) {
                        callback.onDataReceived(dataSnapshot.getValue(Cuidador.class));
                    } else {
                        callback.onFailure("Cuidador con RUT " + rutCuidador + " no encontrado.");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure("Error al obtener cuidador: " + e.getMessage()));
    }

    public void obtenerAbuelosDelCuidador(String rutCuidador, FirebaseDataCallback<List<Abuelo>> callback) {
        DatabaseReference abuelosRef = FirebaseDatabase.getInstance().getReference("abuelos");
        Query query = abuelosRef.orderByChild("cuidadoresAsignados/" + rutCuidador).equalTo(true);

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Abuelo> abuelosAsignados = new ArrayList<>();
                if (snapshot.exists()) {
                    for (DataSnapshot abueloSnap : snapshot.getChildren()) {
                        Abuelo abuelo = abueloSnap.getValue(Abuelo.class);
                        if (abuelo != null) {
                            abuelosAsignados.add(abuelo);
                        }
                    }
                }
                callback.onDataReceived(abuelosAsignados);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void obtenerCuidadorPorCorreo(String correo, FirebaseDataCallback<Cuidador> callback) {
        Query query = databaseReference.orderByChild("correo").equalTo(correo);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                        Cuidador cuidador = dataSnapshot.getValue(Cuidador.class);
                        if (cuidador != null) {
                            callback.onDataReceived(cuidador);
                            return;
                        }
                    }
                }
                callback.onFailure("Cuidador con correo " + correo + " no encontrado.");
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ✅ ELIMINADO: Método para actualizar solo el token FCM del Cuidador
    /*
    public void updateFCMToken(String rutCuidador, String fcmToken, FirebaseCallback callback) {
        if (rutCuidador == null || rutCuidador.isEmpty() || fcmToken == null || fcmToken.isEmpty()) {
            callback.onFailure("RUT del cuidador o FCM Token nulo.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("fcmToken", fcmToken);
        databaseReference.child(rutCuidador).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al actualizar FCM token: " + e.getMessage()));
    }
    */
}