package com.example.vitaly.Controller;

import com.example.vitaly.models.Cuidador;

public interface CuidadorCallback {
    void onCuidadorFetched(Cuidador cuidador);
    void onFailure(String errorMessage);
}