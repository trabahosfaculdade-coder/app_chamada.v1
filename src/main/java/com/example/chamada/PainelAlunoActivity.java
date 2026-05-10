package com.example.chamada;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class PainelAlunoActivity extends AppCompatActivity {

    TextView txtNomeAluno, txtRgmAluno, txtTotalAulas;
    LinearLayout containerAulas;
    ImageButton btnVoltar;
    Button btnLerQrCode;
    DatabaseHelper dbHelper;
    String rgmAluno;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_painel_aluno);

        txtNomeAluno = findViewById(R.id.txtNomeAluno);
        txtRgmAluno = findViewById(R.id.txtRgmAluno);
        txtTotalAulas = findViewById(R.id.txtTotalAulas);
        containerAulas = findViewById(R.id.containerAulas);
        btnVoltar = findViewById(R.id.btnVoltarPainelAluno);
        btnLerQrCode = findViewById(R.id.btnLerQrCode);

        dbHelper = new DatabaseHelper(this);

        rgmAluno = getIntent().getStringExtra("rgm");

        btnVoltar.setOnClickListener(v -> finish());

        btnLerQrCode.setOnClickListener(v -> {
            Intent intent = new Intent(PainelAlunoActivity.this, QrCodeActivity.class);
            intent.putExtra("rgm", rgmAluno);
            startActivity(intent);
        });

        carregarDadosAluno();
        carregarAulasParticipadas();
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarAulasParticipadas();
    }

    private void carregarDadosAluno() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT nome, rgm FROM alunos WHERE rgm = ?",
                new String[]{rgmAluno}
        );

        if (cursor.moveToFirst()) {
            txtNomeAluno.setText(cursor.getString(0));
            txtRgmAluno.setText("RGM: " + cursor.getString(1));
        }

        cursor.close();
        db.close();
    }

    private void carregarAulasParticipadas() {
        containerAulas.removeAllViews();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT qrcodes.nome_qrcode, chamadas.entrada, chamadas.saida " +
                        "FROM chamadas " +
                        "INNER JOIN qrcodes ON chamadas.qr_code = qrcodes.codigo " +
                        "WHERE chamadas.rgm = ? " +
                        "ORDER BY chamadas.id DESC",
                new String[]{rgmAluno}
        );

        int total = cursor.getCount();
        txtTotalAulas.setText("Aulas participadas: " + total);

        if (total == 0) {
            adicionarAula("Nenhuma aula registrada ainda.", "", "");
        }

        while (cursor.moveToNext()) {
            String nomeAula = cursor.getString(0);
            String entrada = cursor.getString(1);
            String saida = cursor.getString(2);

            String tempo = calcularTempo(entrada, saida);

            adicionarAula(nomeAula, "Entrada: " + entrada, "Tempo: " + tempo);
        }

        cursor.close();
        db.close();
    }

    private String calcularTempo(String entrada, String saida) {
        if (entrada == null || saida == null || saida.trim().isEmpty()) {
            return "Em andamento";
        }

        try {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

            java.util.Date dataEntrada = sdf.parse(entrada);
            java.util.Date dataSaida = sdf.parse(saida);

            long diferenca = dataSaida.getTime() - dataEntrada.getTime();

            long minutos = diferenca / (1000 * 60);
            long horas = minutos / 60;
            long minRestantes = minutos % 60;

            if (horas > 0) {
                return horas + "h " + minRestantes + "min";
            } else {
                return minutos + " min";
            }

        } catch (Exception e) {
            return "Não calculado";
        }
    }

    private void adicionarAula(String titulo, String info1, String info2) {
        TextView tv = new TextView(this);

        tv.setText(titulo + "\n" + info1 + "\n" + info2);
        tv.setTextSize(16);
        tv.setTextColor(0xFFFFFFFF);
        tv.setPadding(24, 22, 24, 22);
        tv.setBackgroundColor(0xFF1F2937);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, 18);
        tv.setLayoutParams(params);

        containerAulas.addView(tv);
    }
}