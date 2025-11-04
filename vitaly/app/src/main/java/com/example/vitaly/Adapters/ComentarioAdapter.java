package com.example.vitaly.Adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vitaly.R; // Asegúrate de que esta importación sea correcta para tu proyecto
import com.example.vitaly.models.Comentario; // Asegúrate de que la ruta a tu modelo Comentario sea correcta

import java.util.List;
import java.util.Locale;

public class ComentarioAdapter extends RecyclerView.Adapter<ComentarioAdapter.ComentarioViewHolder> {

    private List<Comentario> comentariosList;

    public ComentarioAdapter(List<Comentario> comentariosList) {
        this.comentariosList = comentariosList;
    }

    @NonNull
    @Override
    public ComentarioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comentario, parent, false);
        return new ComentarioViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ComentarioViewHolder holder, int position) {
        Comentario comentario = comentariosList.get(position);
        holder.tvComentarioMensaje.setText(comentario.getMensaje());
        holder.tvComentarioInfo.setText(String.format(Locale.getDefault(),
                "Enviado por %s el %s",
                comentario.getRemitente(),
                comentario.getFecha()));
        // Si más adelante añades el campo 'tipoRemitente' al modelo Comentario,
        // y un TextView para ello en item_comentario.xml, lo actualizarías aquí:
        // holder.tvComentarioTipoRemitente.setText("(" + comentario.getTipoRemitente() + ")");
    }

    @Override
    public int getItemCount() {
        return comentariosList.size();
    }

    // Método para actualizar los datos del adaptador
    public void setComentarios(List<Comentario> newComentarios) {
        this.comentariosList = newComentarios;
        notifyDataSetChanged(); // Notifica al RecyclerView que los datos han cambiado
    }

    static class ComentarioViewHolder extends RecyclerView.ViewHolder {
        TextView tvComentarioMensaje;
        TextView tvComentarioInfo;
        // TextView tvComentarioTipoRemitente; // Si lo añades en item_comentario.xml

        public ComentarioViewHolder(@NonNull View itemView) {
            super(itemView);
            tvComentarioMensaje = itemView.findViewById(R.id.tvComentarioMensaje);
            tvComentarioInfo = itemView.findViewById(R.id.tvComentarioInfo);
            // Si lo añades en item_comentario.xml:
            // tvComentarioTipoRemitente = itemView.findViewById(R.id.tvComentarioTipoRemitente);
        }
    }
}