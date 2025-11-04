package com.example.vitaly.Controller;

public interface FirebaseDataCallback<T> {
    void onDataReceived(T data);
    void onFailure(String errorMessage);
}