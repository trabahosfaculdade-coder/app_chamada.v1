package com.example.chamada;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AdminLoginActivity extends AppCompatActivity {

    private static final String USUARIO_ADMIN = "admin";
    private static final String SENHA_ADMIN = "1234";

    EditText etUsuarioAdmin, etSenhaAdmin;
    Button btnEntrarAdmin;
    ImageButton btnVoltar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        etUsuarioAdmin = findViewById(R.id.etUsuarioAdmin);
        etSenhaAdmin = findViewById(R.id.etSenhaAdmin);
        btnEntrarAdmin = findViewById(R.id.btnEntrarAdmin);
        btnVoltar = findViewById(R.id.btnVoltar);

        btnVoltar.setOnClickListener(v -> finish());
        btnEntrarAdmin.setOnClickListener(v -> fazerLogin());
    }

    private void fazerLogin() {
        String usuario = etUsuarioAdmin.getText().toString().trim();
        String senha = etSenhaAdmin.getText().toString().trim();

        if (usuario.equals(USUARIO_ADMIN) && senha.equals(SENHA_ADMIN)) {
            startActivity(new Intent(this, AdminPainelActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Login inválido", Toast.LENGTH_SHORT).show();
        }
    }
}