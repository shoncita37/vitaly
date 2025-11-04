package com.example.vitaly.Controller;

import android.net.Uri;
import androidx.annotation.NonNull;

import com.example.vitaly.models.Abuelo;
import com.example.vitaly.models.Familiar; // Asegúrate de que este modelo NO tenga el campo 'fcmToken'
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
import java.util.HashMap;

import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.Controller.FamiliarDataCallback; // Mantener si la sigues usando en algún otro lugar, si no, puedes quitarla.


public class FamiliarController {

    private final DatabaseReference databaseReference;
    private final StorageReference storageReference;

    public FamiliarController() {
        databaseReference = FirebaseDatabase.getInstance().getReference("familiares");
        storageReference = FirebaseStorage.getInstance().getReference("fotos_perfil/familiares");
    }

    public void registrarFamiliarConFoto(Familiar familiar, Uri fotoUri, FirebaseCallback callback) {
        if (familiar == null || familiar.getRut() == null || familiar.getRut().isEmpty()) {
            callback.onFailure("Datos del familiar incompletos o RUT nulo.");
            return;
        }

        if (fotoUri != null) {
            StorageReference fotoRef = storageReference.child(familiar.getRut() + ".jpg");
            fotoRef.putFile(fotoUri)
                    .addOnSuccessListener(taskSnapshot -> fotoRef.getDownloadUrl()
                            .addOnSuccessListener(uri -> {
                                familiar.setFotoUrl(uri.toString());
                                databaseReference.child(familiar.getRut()).setValue(familiar)
                                        .addOnSuccessListener(aVoid -> callback.onSuccess())
                                        .addOnFailureListener(e -> callback.onFailure("Error al guardar familiar: " + e.getMessage()));
                            })
                            .addOnFailureListener(e -> callback.onFailure("Error al obtener URL de la foto: " + e.getMessage()))
                    )
                    .addOnFailureListener(e -> callback.onFailure("Error al subir la foto: " + e.getMessage()));
        } else {
            if(familiar.getFotoUrl() == null || familiar.getFotoUrl().isEmpty()){
                familiar.setFotoUrl("android.resource://com.example.vitaly/drawable/default_familiar");
            }
            databaseReference.child(familiar.getRut()).setValue(familiar)
                    .addOnSuccessListener(aVoid -> callback.onSuccess())
                    .addOnFailureListener(e -> callback.onFailure("Error al guardar familiar: " + e.getMessage()));
        }
    }

    public void eliminarFamiliarCompleto(String rutFamiliar, FirebaseCallback callback) {
        if (rutFamiliar == null || rutFamiliar.isEmpty()) {
            callback.onFailure("RUT del familiar nulo para eliminar.");
            return;
        }
        storageReference.child(rutFamiliar + ".jpg").delete()
                .addOnSuccessListener(aVoid -> eliminarDatosFamiliarDB(rutFamiliar, callback))
                .addOnFailureListener(e -> {
                    if (e instanceof StorageException && ((StorageException) e).getErrorCode() == StorageException.ERROR_OBJECT_NOT_FOUND) {
                        eliminarDatosFamiliarDB(rutFamiliar, callback);
                    } else {
                        callback.onFailure("Error al eliminar foto del familiar: " + e.getMessage());
                    }
                });
    }

    private void eliminarDatosFamiliarDB(String rutFamiliar, FirebaseCallback callback) {
        databaseReference.child(rutFamiliar).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al eliminar datos del familiar: " + e.getMessage()));
    }

    public void obtenerFamiliar(String rutFamiliar, FirebaseDataCallback<Familiar> callback) {
        if (rutFamiliar == null || rutFamiliar.isEmpty()) {
            callback.onFailure("RUT del familiar nulo para obtener.");
            return;
        }
        databaseReference.child(rutFamiliar).get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists()) {
                        callback.onDataReceived(dataSnapshot.getValue(Familiar.class));
                    } else {
                        callback.onFailure("Familiar con RUT " + rutFamiliar + " no encontrado.");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure("Error al obtener familiar: " + e.getMessage()));
    }

    public void obtenerAbuelosDelFamiliar(String rutFamiliar, FirebaseDataCallback<List<Abuelo>> callback) {
        DatabaseReference abuelosRef = FirebaseDatabase.getInstance().getReference("abuelos");
        Query query = abuelosRef.orderByChild("familiaresAsignados/" + rutFamiliar).equalTo(true);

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

    public void obtenerFamiliarPorCorreo(String correo, FirebaseDataCallback<Familiar> callback) {
        Query query = databaseReference.orderByChild("correo").equalTo(correo);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                        Familiar familiar = dataSnapshot.getValue(Familiar.class);
                        if (familiar != null) {
                            callback.onDataReceived(familiar);
                            return;
                        }
                    }
                }
                callback.onFailure("Familiar con correo " + correo + " no encontrado.");
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ✅ ELIMINADO: Método para actualizar solo el token FCM del Familiar
    /*
    public void updateFCMToken(String rutFamiliar, String fcmToken, FirebaseCallback callback) {
        if (rutFamiliar == null || rutFamiliar.isEmpty() || fcmToken == null || fcmToken.isEmpty()) {
            callback.onFailure("RUT del familiar o FCM Token nulo.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("fcmToken", fcmToken);
        databaseReference.child(rutFamiliar).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure("Error al actualizar FCM token: " + e.getMessage()));
    }
    */
}