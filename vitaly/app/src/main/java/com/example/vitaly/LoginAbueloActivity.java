package com.example.vitaly;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vitaly.Controller.AbueloController;
// ✅ Se importa la interfaz centralizada
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;

public class LoginAbueloActivity extends AppCompatActivity {

    private EditText etRutLoginAbuelo;
    private Button btnIngresarAbuelo;
    private AbueloController abueloController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login_abuelo);

        abueloController = new AbueloController();
        etRutLoginAbuelo = findViewById(R.id.etRutLoginAbuelo);
        btnIngresarAbuelo = findViewById(R.id.btnIngresarAbuelo);

        btnIngresarAbuelo.setOnClickListener(v -> verificarRutEIngresar());
    }

    private void verificarRutEIngresar() {
        String rut = etRutLoginAbuelo.getText().toString().trim();

        if (TextUtils.isEmpty(rut)) {
            Toast.makeText(this, "Por favor, ingresa tu RUT.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ ESTA ES LA LLAMADA CORREGIDA
        // Usa la interfaz 'FirebaseDataCallback' directamente, sin el 'AbueloController.'
        abueloController.obtenerAbuelo(rut, new FirebaseDataCallback<Abuelo>() {
            @Override
            public void onDataReceived(Abuelo abuelo) {
                // Si el abuelo existe, abrimos el monitor y le pasamos el RUT
                Toast.makeText(LoginAbueloActivity.this, "¡Bienvenido/a, " + abuelo.getNombre() + "!", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(LoginAbueloActivity.this, MonitorAbuelo.class);
                intent.putExtra("RUT_ABUELO", rut);
                startActivity(intent);
                finish(); // Cerramos esta pantalla de login
            }

            @Override
            public void onFailure(String errorMessage) {
                // Si el RUT no se encuentra, mostramos un error
                Toast.makeText(LoginAbueloActivity.this, "RUT no encontrado. Verifica tus datos.", Toast.LENGTH_LONG).show();
            }
        });
    }
}