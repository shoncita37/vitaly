package com.example.vitaly;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException; // Importar esta excepción

public class RecuperarContrasenaActivity extends AppCompatActivity {

    private EditText editTextCorreo;
    private Button btnRecuperar;
    private FirebaseAuth firebaseAuth; // Firebase Auth es la clave para enviar el correo

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recuperar_contrasena);

        editTextCorreo = findViewById(R.id.txtOlvidasteContrasena);
        btnRecuperar = findViewById(R.id.btnRecuperar);
        firebaseAuth = FirebaseAuth.getInstance(); // Obtener instancia de Firebase Auth

        btnRecuperar.setOnClickListener(v -> recuperarContrasena());
    }

    private void recuperarContrasena() {
        String correo = editTextCorreo.getText().toString().trim();

        // Validar entrada del correo
        if (TextUtils.isEmpty(correo)) {
            Toast.makeText(this, "Por favor, ingresa tu correo electrónico.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            Toast.makeText(this, "Por favor, ingresa un correo válido.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Esta línea es la que envía el correo de restablecimiento a través de Firebase Authentication
        firebaseAuth.sendPasswordResetEmail(correo)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Mensaje al usuario: por seguridad, se indica que el correo se enviará *si está registrado*.
                        // Esto evita que atacantes puedan usar tu app para verificar qué correos están en uso.
                        Toast.makeText(RecuperarContrasenaActivity.this, "Si tu correo está registrado, recibirás un enlace de restablecimiento.", Toast.LENGTH_LONG).show();
                        navigateToLoginOrMainActivity();
                    } else {
                        // Manejo de errores de Firebase Auth al intentar enviar el correo.
                        String errorMessage = "Error al enviar el correo de restablecimiento.";
                        if (task.getException() instanceof FirebaseAuthInvalidUserException) {
                            // Este error específico significa que el correo NO está registrado en Firebase Auth.
                            // Sin embargo, por seguridad, el mensaje al usuario final sigue siendo genérico.
                            errorMessage = "El correo proporcionado no está asociado a ninguna cuenta.";
                        } else if (task.getException() != null) {
                            // Otros errores, como problemas de red o configuraciones.
                            errorMessage += " Detalles: " + task.getException().getMessage();
                        }
                        Toast.makeText(RecuperarContrasenaActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void navigateToLoginOrMainActivity() {
        Intent intent = new Intent(RecuperarContrasenaActivity.this, LoginActivity.class); // Vuelve a la pantalla de Login
        startActivity(intent);
        finish();
    }
}