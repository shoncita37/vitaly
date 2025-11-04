package com.example.vitaly;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast; // Mantener Toast para mensajes de error, si aplica
import androidx.appcompat.app.AppCompatActivity;

// Ya no necesitamos AlertDialog, EditText, DataSnapshot, DatabaseError,
// DatabaseReference, FirebaseDatabase, ValueEventListener aquí,
// ya que la verificación del abuelo se moverá a las actividades específicas de registro.
// import android.app.AlertDialog;
// import android.widget.EditText;
// import com.google.firebase.database.DataSnapshot;
// import com.google.firebase.database.DatabaseError;
// import com.google.firebase.database.DatabaseReference;
// import com.google.firebase.database.FirebaseDatabase;
// import com.google.firebase.database.ValueEventListener;

public class RegistroSeleccionActivity extends AppCompatActivity {

    private Button btnRegistrarAbuelo, btnRegistrarFamiliar, btnRegistrarCuidador;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_seleccion); // Asegúrate de que este layout exista y esté actualizado

        // ✅ Nuevos IDs y lógica de conexión a los botones
        btnRegistrarAbuelo = findViewById(R.id.btnRegistrarAbuelo);
        btnRegistrarFamiliar = findViewById(R.id.btnRegistrarFamiliar); // Asumo que cambiaste el ID
        btnRegistrarCuidador = findViewById(R.id.btnRegistrarCuidador);

        // ✅ Lógica: Botón para REGISTRAR ABUELO primero
        btnRegistrarAbuelo.setOnClickListener(v -> {
            Intent intent = new Intent(RegistroSeleccionActivity.this, RegistroAbueloActivity.class);
            startActivity(intent);
        });

        // ✅ Lógica: Botón para REGISTRAR FAMILIAR
        btnRegistrarFamiliar.setOnClickListener(v -> {
            Intent intent = new Intent(RegistroSeleccionActivity.this, RegistroFamiliarActivity.class);
            // Ya no pasamos RUT abuelo desde aquí. Se pedirá en RegistroFamiliarActivity.
            startActivity(intent);
        });

        // ✅ Lógica: Botón para REGISTRAR CUIDADOR
        btnRegistrarCuidador.setOnClickListener(v -> {
            Intent intent = new Intent(RegistroSeleccionActivity.this, RegistroCuidadorActivity.class);
            // Ya no pasamos RUT abuelo desde aquí. Se pedirá en RegistroCuidadorActivity.
            startActivity(intent);
        });
    }

    // ✅ Métodos showRUTInputDialog y verificarExistenciaAbueloEnFirebase ELIMINADOS de aquí.
    // Estos se moverán a RegistroFamiliarActivity y RegistroCuidadorActivity.
}