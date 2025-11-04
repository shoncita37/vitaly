package com.example.vitaly.models;

import com.google.firebase.database.IgnoreExtraProperties;

@IgnoreExtraProperties
public class Cuidador {
    private String rut; // Clave principal del nodo en Realtime Database
    private String nombre;
    private String apellido;
    private String correo;
    private String telefono;
    private String direccion;
    private String fotoUrl;
    // private String fcmToken; // ✅ ELIMINADA: Campo para almacenar el token FCM del dispositivo

    public Cuidador() {
        // Constructor vacío necesario para Firebase
    }

    // Constructor que usarás para el registro inicial (sin fcmToken)
    public Cuidador(String rut, String nombre, String apellido, String correo, String telefono, String direccion, String fotoUrl) {
        this.rut = rut;
        this.nombre = nombre;
        this.apellido = apellido;
        this.correo = correo;
        this.telefono = telefono;
        this.direccion = direccion;
        this.fotoUrl = fotoUrl;
    }

    // ✅ ELIMINADO: Constructor con fcmToken
    /*
    public Cuidador(String rut, String nombre, String apellido, String correo, String telefono, String direccion, String fotoUrl, String fcmToken) {
        this.rut = rut;
        this.nombre = nombre;
        this.apellido = apellido;
        this.correo = correo;
        this.telefono = telefono;
        this.direccion = direccion;
        this.fotoUrl = fotoUrl;
        this.fcmToken = fcmToken; // Asignar fcmToken
    }
    */

    // --- Getters y Setters ---
    // getUid() y setUid() eliminados
    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    // ✅ ELIMINADOS: Getters y Setters para fcmToken
    /*
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    */
}