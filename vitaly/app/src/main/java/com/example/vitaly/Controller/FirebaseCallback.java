// En com.example.vitaly.Controller.FirebaseCallback.java
package com.example.vitaly.Controller;

public interface FirebaseCallback {
    void onSuccess(); // <-- ¡Así es como debe estar! Sin String
    void onFailure(String errorMessage);
}