package com.example.vitaly;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class EmergencyContactsActivity extends AppCompatActivity {

    private RecyclerView recyclerViewContacts;
    private EmergencyContactAdapter adapter;
    private List<EmergencyContact> contactList;
    private Button btnBackToVitalSignsMonitor;
    private Button btnAddContact;

    private static final String PREFS_NAME = "EmergencyContactsPrefs";
    private static final String CONTACTS_KEY = "contacts";
    private static final int REQUEST_CALL_PHONE_PERMISSION = 123;
    private static final String TAG = "EmergencyContacts";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_contacts);

        initUI();
        loadContacts();
        setupRecyclerView();

        btnBackToVitalSignsMonitor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnAddContact.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddEditContactDialog(null);
            }
        });
    }

    private void initUI() {
        recyclerViewContacts = findViewById(R.id.recyclerViewContacts);
        btnAddContact = findViewById(R.id.btnAddContact);
        btnBackToVitalSignsMonitor = findViewById(R.id.btnBackToVitalSignsMonitor);
    }

    private void setupRecyclerView() {
        recyclerViewContacts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EmergencyContactAdapter(this, contactList);
        recyclerViewContacts.setAdapter(adapter);
    }

    private void loadContacts() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        String json = prefs.getString(CONTACTS_KEY, null);
        Type type = new TypeToken<ArrayList<EmergencyContact>>() {}.getType();
        contactList = gson.fromJson(json, type);

        if (contactList == null) {
            contactList = new ArrayList<>();
        }
        Log.d(TAG, "Contacts loaded: " + contactList.size());
    }

    private void saveContacts() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        Gson gson = new Gson();
        String json = gson.toJson(contactList);
        editor.putString(CONTACTS_KEY, json);
        editor.apply();
        Log.d(TAG, "Contacts saved: " + contactList.size());
    }

    private void showAddEditContactDialog(final EmergencyContact contactToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(contactToEdit == null ? "Agregar Contacto" : "Editar Contacto");

        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_edit_contact, null);
        builder.setView(dialogView);

        final EditText etName = dialogView.findViewById(R.id.etContactName);
        final EditText etAddress = dialogView.findViewById(R.id.etContactAddress);
        final EditText etPhone = dialogView.findViewById(R.id.etContactPhone);
        final EditText etRelationship = dialogView.findViewById(R.id.etContactRelationship);

        if (contactToEdit != null) {
            etName.setText(contactToEdit.getName());
            etAddress.setText(contactToEdit.getAddress());
            etPhone.setText(contactToEdit.getPhone());
            etRelationship.setText(contactToEdit.getRelationship());
        }

        builder.setPositiveButton(contactToEdit == null ? "Agregar" : "Guardar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String name = etName.getText().toString().trim();
                String address = etAddress.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                String relationship = etRelationship.getText().toString().trim();

                if (TextUtils.isEmpty(name) || TextUtils.isEmpty(phone)) {
                    Toast.makeText(EmergencyContactsActivity.this, "Nombre y Teléfono son obligatorios.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!phone.matches("^\\+?[0-9\\s\\-()]*$")) {
                    Toast.makeText(EmergencyContactsActivity.this, "Formato de teléfono inválido.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (contactToEdit == null) {
                    EmergencyContact newContact = new EmergencyContact(name, address, phone, relationship);
                    contactList.add(newContact);
                    Toast.makeText(EmergencyContactsActivity.this, "Contacto agregado.", Toast.LENGTH_SHORT).show();
                } else {
                    contactToEdit.setName(name);
                    contactToEdit.setAddress(address);
                    contactToEdit.setPhone(phone);
                    contactToEdit.setRelationship(relationship);
                    Toast.makeText(EmergencyContactsActivity.this, "Contacto actualizado.", Toast.LENGTH_SHORT).show();
                }
                saveContacts();
                adapter.notifyDataSetChanged();
                dialog.dismiss();
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private class EmergencyContactAdapter extends RecyclerView.Adapter<EmergencyContactAdapter.ContactViewHolder> {

        private Context context;
        private List<EmergencyContact> contacts;

        public EmergencyContactAdapter(Context context, List<EmergencyContact> contacts) {
            this.context = context;
            this.contacts = contacts;
        }

        @NonNull
        @Override
        public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_emergency_contact, parent, false);
            return new ContactViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ContactViewHolder holder, @SuppressLint("RecyclerView") int position) {
            final EmergencyContact contact = contacts.get(position);

            holder.tvName.setText(contact.getName());
            holder.tvPhone.setText(contact.getPhone());
            holder.tvAddress.setText(TextUtils.isEmpty(contact.getAddress()) ? "Dirección: N/A" : "Dirección: " + contact.getAddress());
            holder.tvRelationship.setText(TextUtils.isEmpty(contact.getRelationship()) ? "Parentesco: N/A" : "Parentesco: " + contact.getRelationship());

            // Verificaciones de nulidad y logs para los botones (para depuración)
            if (holder.btnCall != null) {
                holder.btnCall.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        performCall(contact.getPhone());
                    }
                });
            } else {
                Log.e(TAG, "ERROR: btnContactItemCall es NULL en onBindViewHolder para posición: " + position + ". Verifica item_emergency_contact.xml ID.");
            }

            if (holder.btnEdit != null) {
                holder.btnEdit.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showAddEditContactDialog(contact);
                    }
                });
            } else {
                Log.e(TAG, "ERROR: btnContactItemEdit es NULL en onBindViewHolder para posición: " + position + ". Verifica item_emergency_contact.xml ID.");
            }

            if (holder.btnDelete != null) {
                holder.btnDelete.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        new AlertDialog.Builder(context)
                                .setTitle("Eliminar Contacto")
                                .setMessage("¿Estás seguro de que quieres eliminar a " + contact.getName() + "?")
                                .setPositiveButton("Eliminar", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        int currentPosition = holder.getAdapterPosition();
                                        if (currentPosition != RecyclerView.NO_POSITION) {
                                            contactList.remove(currentPosition);
                                            saveContacts();
                                            notifyItemRemoved(currentPosition);
                                            Toast.makeText(context, "Contacto eliminado.", Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                })
                                .setNegativeButton("Cancelar", null)
                                .show();
                    }
                });
            } else {
                Log.e(TAG, "ERROR: btnContactItemDelete es NULL en onBindViewHolder para posición: " + position + ". Verifica item_emergency_contact.xml ID.");
            }
        }

        @Override
        public int getItemCount() {
            return contacts.size();
        }

        public class ContactViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvAddress, tvPhone, tvRelationship;
            Button btnCall, btnEdit, btnDelete;

            public ContactViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvContactItemName);
                tvAddress = itemView.findViewById(R.id.tvContactItemAddress);
                tvPhone = itemView.findViewById(R.id.tvContactItemPhone);
                tvRelationship = itemView.findViewById(R.id.tvContactItemRelationship);

                // ¡CORRECCIÓN CRÍTICA: Inicializar btnCall aquí!

                btnEdit = itemView.findViewById(R.id.btnContactItemEdit);
                btnDelete = itemView.findViewById(R.id.btnContactItemDelete);
            }
        }

        private void performCall(String numberToCall) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                Intent callIntent = new Intent(Intent.ACTION_CALL);
                callIntent.setData(Uri.parse("tel:" + numberToCall));
                try {
                    context.startActivity(callIntent);
                    Toast.makeText(context, "Llamando a: " + numberToCall + "...", Toast.LENGTH_SHORT).show();
                } catch (SecurityException e) {
                    Toast.makeText(context, "Error de seguridad. Permiso de llamada denegado.", Toast.LENGTH_LONG).show();
                    Log.e(TAG, "SecurityException al llamar: " + e.getMessage());
                }
            } else {
                ActivityCompat.requestPermissions((EmergencyContactsActivity) context,
                        new String[]{Manifest.permission.CALL_PHONE},
                        REQUEST_CALL_PHONE_PERMISSION);
                Toast.makeText(context, "Permiso de llamada necesario.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CALL_PHONE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permiso de llamada concedido. Intenta la llamada de nuevo.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Permiso de llamada denegado. No se puede realizar la llamada.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private static class EmergencyContact {
        private String name;
        private String address;
        private String phone;
        private String relationship;

        public EmergencyContact(String name, String address, String phone, String relationship) {
            this.name = name;
            this.address = address;
            this.phone = phone;
            this.relationship = relationship;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getRelationship() { return relationship; }
        public void setRelationship(String relationship) { this.relationship = relationship; }
    }
}