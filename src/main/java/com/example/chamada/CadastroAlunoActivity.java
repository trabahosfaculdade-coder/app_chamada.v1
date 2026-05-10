package com.example.chamada;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class CadastroAlunoActivity extends AppCompatActivity {

    EditText etNome, etCurso, etRgmCadastro;
    Button btnSalvarAluno;
    ImageButton btnVoltar;
    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cadastro_aluno);

        etNome = findViewById(R.id.etNome);
        etCurso = findViewById(R.id.etCurso);
        etRgmCadastro = findViewById(R.id.etRgmCadastro);
        btnSalvarAluno = findViewById(R.id.btnSalvarAluno);
        btnVoltar = findViewById(R.id.btnVoltar);

        dbHelper = new DatabaseHelper(this);

        btnVoltar.setOnClickListener(v -> finish());
        btnSalvarAluno.setOnClickListener(v -> salvarAluno());
    }

    private void salvarAluno() {
        String nome = etNome.getText().toString().trim();
        String curso = etCurso.getText().toString().trim();
        String rgm = etRgmCadastro.getText().toString().trim();

        if (nome.isEmpty() || curso.isEmpty() || rgm.isEmpty()) {
            Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show();
            return;
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("nome", nome);
        values.put("curso", curso);
        values.put("rgm", rgm);

        long resultado = db.insert("alunos", null, values);

        if (resultado == -1) {
            Toast.makeText(this, "Erro: RGM já cadastrado", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Aluno cadastrado com sucesso!", Toast.LENGTH_SHORT).show();
            finish();
        }

        db.close();
    }
}