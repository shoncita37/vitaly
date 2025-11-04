package com.example.vitaly;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vitaly.Adapters.ComentarioAdapter; // Asegúrate de que la ruta sea correcta
import com.example.vitaly.models.Comentario;       // Asegúrate de que la ruta sea correcta
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections; // Para Collections.reverse() o sort
import java.util.Comparator;  // Para ordenar por fecha
import java.util.List;

public class HistorialComentariosActivity extends AppCompatActivity {

    private static final String TAG = "HistorialComentarios";

    private TextView tvAbueloNombreHistorial;
    private RecyclerView rvComentarios;
    private ComentarioAdapter comentarioAdapter;
    private List<Comentario> comentariosList;
    private DatabaseReference dbRefComentarios;
    private ValueEventListener comentariosListener;

    private String rutAbuelo;    // RUT del abuelo cuyo historial se mostrará
    private String nombreAbuelo; // Nombre del abuelo (opcional, para el título)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historial_comentarios);

        tvAbueloNombreHistorial = findViewById(R.id.tvAbueloNombreHistorial);
        rvComentarios = findViewById(R.id.rvComentarios);

        // Obtener el RUT y el nombre del abuelo del Intent
        rutAbuelo = getIntent().getStringExtra("RUT_ABUELO");
        nombreAbuelo = getIntent().getStringExtra("NOMBRE_ABUELO"); // Recibimos el nombre aquí

        if (rutAbuelo == null || rutAbuelo.isEmpty()) {
            Toast.makeText(this, "Error: RUT del abuelo no proporcionado.", Toast.LENGTH_SHORT).show();
            finish(); // Cierra la actividad si no hay RUT
            return;
        }

        // Establecer el título de la actividad con el nombre del abuelo
        if (nombreAbuelo != null && !nombreAbuelo.isEmpty()) {
            tvAbueloNombreHistorial.setText("Para Abuelo: " + nombreAbuelo);
        } else {
            tvAbueloNombreHistorial.setText("Para Abuelo: " + rutAbuelo); // Fallback si el nombre no se pasó
        }

        // Configurar RecyclerView
        rvComentarios.setLayoutManager(new LinearLayoutManager(this));
        comentariosList = new ArrayList<>();
        comentarioAdapter = new ComentarioAdapter(comentariosList);
        rvComentarios.setAdapter(comentarioAdapter);

        // Inicializar referencia a Firebase
        dbRefComentarios = FirebaseDatabase.getInstance()
                .getReference("abuelos")
                .child(rutAbuelo)
                .child("comentarios");

        cargarComentarios();
    }

    private void cargarComentarios() {
        // Remover listener anterior si ya existía (importante para evitar duplicados en la escucha)
        if (comentariosListener != null) {
            dbRefComentarios.removeEventListener(comentariosListener);
        }

        comentariosListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                comentariosList.clear(); // Limpiar la lista antes de añadir los nuevos datos
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Comentario comentario = postSnapshot.getValue(Comentario.class);
                    if (comentario != null) {
                        comentariosList.add(comentario);
                    }
                }

                // Ordenar los comentarios por fecha (más reciente primero).
                // Si las claves de Firebase son timestamps ("yyyy-MM-dd HH:mm:ss"),
                // ya vienen ordenadas por defecto de forma ascendente (más antiguo primero).
                // Para mostrar el más reciente arriba, invertimos la lista o usamos un Comparator.
                Collections.sort(comentariosList, (c1, c2) -> c2.getFecha().compareTo(c1.getFecha())); // Más reciente primero

                comentarioAdapter.setComentarios(comentariosList); // Actualizar el adaptador
                Log.d(TAG, "Comentarios cargados: " + comentariosList.size());

                if (comentariosList.isEmpty()) {
                    Toast.makeText(HistorialComentariosActivity.this, "No hay comentarios para este abuelo.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(HistorialComentariosActivity.this, "Error al cargar comentarios: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Error al cargar comentarios", error.toException());
            }
        };
        dbRefComentarios.addValueEventListener(comentariosListener); // Adjuntar el listener en tiempo real
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remover el listener de Firebase cuando la actividad se destruye para evitar fugas de memoria
        if (dbRefComentarios != null && comentariosListener != null) {
            dbRefComentarios.removeEventListener(comentariosListener);
            Log.d(TAG, "Listener de comentarios removido en onDestroy.");
        }
    }
}