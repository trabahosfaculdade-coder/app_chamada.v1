package com.example.chamada;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    EditText etRgm;
    Button btnEntrarAluno, btnCadastrar, btnAdmin;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etRgm = findViewById(R.id.etRgm);
        btnEntrarAluno = findViewById(R.id.btnEntrarAluno);
        btnCadastrar = findViewById(R.id.btnCadastrar);
        btnAdmin = findViewById(R.id.btnAdmin);

        dbHelper = new DatabaseHelper(this);

        btnEntrarAluno.setOnClickListener(v -> entrarPainelAluno());

        btnCadastrar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CadastroAlunoActivity.class);
            startActivity(intent);
        });

        btnAdmin.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AdminLoginActivity.class);
            startActivity(intent);
        });
    }

    private void entrarPainelAluno() {
        String rgm = etRgm.getText().toString().trim();

        if (rgm.isEmpty()) {
            Toast.makeText(this, "Digite o RGM", Toast.LENGTH_SHORT).show();
            return;
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT nome FROM alunos WHERE rgm = ?",
                new String[]{rgm}
        );

        if (cursor.moveToFirst()) {
            Intent intent = new Intent(MainActivity.this, PainelAlunoActivity.class);
            intent.putExtra("rgm", rgm);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Aluno não encontrado. Faça o cadastro primeiro.", Toast.LENGTH_LONG).show();
        }

        cursor.close();
        db.close();
    }
}