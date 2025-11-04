package com.example.vitaly.models; // Asegúrate de que esta ruta de paquete sea la correcta

public class Comentario {
    private String mensaje;
    private String fecha;
    private String remitente;
    private String idRemitente; // Opcional, pero útil para identificar al usuario

    public Comentario() {
        // Constructor vacío requerido para Firebase
    }

    public Comentario(String mensaje, String fecha, String remitente, String idRemitente) {
        this.mensaje = mensaje;
        this.fecha = fecha;
        this.remitente = remitente;
        this.idRemitente = idRemitente;
    }

    // Getters
    public String getMensaje() {
        return mensaje;
    }

    public String getFecha() {
        return fecha;
    }

    public String getRemitente() {
        return remitente;
    }

    public String getIdRemitente() {
        return idRemitente;
    }

    // Setters (opcionales si no necesitas modificarlos después de crearlos)
    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public void setRemitente(String remitente) {
        this.remitente = remitente;
    }

    public void setIdRemitente(String idRemitente) {
        this.idRemitente = idRemitente;
    }
}