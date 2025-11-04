package com.example.vitaly.Controller;

import com.example.vitaly.models.Familiar;

public interface FamiliarDataCallback {
    void onSuccess(Familiar familiar);
    void onFailure(String errorMessage);
}