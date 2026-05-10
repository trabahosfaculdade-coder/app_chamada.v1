package com.example.chamada;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class AdminPainelActivity extends AppCompatActivity {

    LinearLayout containerAlunos;
    LinearLayout containerListaAlunos;

    ImageButton btnVoltar;

    Button btnCriarQrCode;
    Button btnRetomarQrCode;
    Button btnRelatorioPresenca;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_painel);

        containerAlunos = findViewById(R.id.containerAlunos);
        containerListaAlunos = findViewById(R.id.containerListaAlunos);

        btnVoltar = findViewById(R.id.btnVoltar);
        btnCriarQrCode = findViewById(R.id.btnCriarQrCode);
        btnRetomarQrCode = findViewById(R.id.btnRetomarQrCode);
        btnRelatorioPresenca = findViewById(R.id.btnRelatorioPresenca);

        dbHelper = new DatabaseHelper(this);

        btnVoltar.setOnClickListener(v -> finish());

        btnCriarQrCode.setOnClickListener(v -> confirmarCriacaoQrCode());

        btnRetomarQrCode.setOnClickListener(v -> retomarQrCode());

        btnRelatorioPresenca.setOnClickListener(v -> {
            Intent intent = new Intent(AdminPainelActivity.this, RelatorioPresencaActivity.class);
            startActivity(intent);
        });

        carregarAlunos();
    }

    private void confirmarCriacaoQrCode() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 40, 60, 10);

        TextView titulo = new TextView(this);
        titulo.setText("Criar QR Code");
        titulo.setTextColor(Color.WHITE);
        titulo.setTextSize(22);
        titulo.setTypeface(null, Typeface.BOLD);

        EditText inputNomeQr = new EditText(this);
        inputNomeQr.setHint("Digite o nome do QR Code");
        inputNomeQr.setHintTextColor(Color.GRAY);
        inputNomeQr.setTextColor(Color.WHITE);

        layout.addView(titulo);
        layout.addView(inputNomeQr);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(layout)
                .setPositiveButton("Criar", null)
                .setNegativeButton("Cancelar", null)
                .create();

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.dialog_bg);
        }

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(Color.parseColor("#00E5FF"));

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(Color.WHITE);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String nomeQr = inputNomeQr.getText().toString().trim();

                    if (nomeQr.isEmpty()) {
                        inputNomeQr.setError("Digite um nome");
                        return;
                    }

                    gerarNovoQrCode(nomeQr);
                    dialog.dismiss();
                });
    }

    private void gerarNovoQrCode(String nomeQr) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.execSQL("UPDATE qrcodes SET ativo = 0");

        String codigoUnico = "AULA_" + UUID.randomUUID().toString().substring(0, 8);

        ContentValues values = new ContentValues();
        values.put("nome_qrcode", nomeQr);
        values.put("codigo", codigoUnico);
        values.put("data_criacao",
                new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                        .format(new Date()));
        values.put("ativo", 1);

        db.insert("qrcodes", null, values);
        db.close();

        mostrarQrCode(nomeQr, codigoUnico);
    }

    private void retomarQrCode() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT nome_qrcode, codigo FROM qrcodes WHERE ativo = 1 ORDER BY id DESC LIMIT 1",
                null
        );

        if (cursor.moveToFirst()) {
            mostrarQrCode(cursor.getString(0), cursor.getString(1));
        } else {
            Toast.makeText(this, "Nenhum QR Code ativo encontrado", Toast.LENGTH_SHORT).show();
        }

        cursor.close();
        db.close();
    }

    private void mostrarQrCode(String nomeQr, String codigo) {
        try {
            Bitmap bitmap = gerarImagemQrCode(codigo);

            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(50, 50, 50, 30);
            layout.setGravity(Gravity.CENTER_HORIZONTAL);
            layout.setBackgroundColor(Color.parseColor("#111827"));

            TextView titulo = new TextView(this);
            titulo.setText(nomeQr);
            titulo.setTextColor(Color.WHITE);
            titulo.setTextSize(24);
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setGravity(Gravity.CENTER);
            titulo.setPadding(0, 0, 0, 20);

            LinearLayout qrCard = new LinearLayout(this);
            qrCard.setOrientation(LinearLayout.VERTICAL);
            qrCard.setPadding(30, 30, 30, 30);
            qrCard.setBackgroundColor(Color.WHITE);
            qrCard.setGravity(Gravity.CENTER);

            ImageView imageView = new ImageView(this);
            imageView.setImageBitmap(bitmap);

            LinearLayout.LayoutParams qrParams =
                    new LinearLayout.LayoutParams(650, 650);
            imageView.setLayoutParams(qrParams);

            qrCard.addView(imageView);

            TextView codigoTexto = new TextView(this);
            codigoTexto.setText("Código: " + codigo);
            codigoTexto.setTextColor(Color.parseColor("#00E5FF"));
            codigoTexto.setTextSize(16);
            codigoTexto.setGravity(Gravity.CENTER);
            codigoTexto.setPadding(0, 20, 0, 25);

            layout.addView(titulo);
            layout.addView(qrCard);
            layout.addView(codigoTexto);

            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setView(layout)
                    .setPositiveButton("Fechar", null)
                    .setNegativeButton("Finalizar", null)
                    .create();

            dialog.show();

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.WHITE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(Color.RED);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setOnClickListener(v -> {
                        confirmarFinalizarQrCode(codigo, dialog);
                    });

        } catch (Exception e) {
            Toast.makeText(this, "Erro ao gerar QR Code", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmarFinalizarQrCode(String codigo, AlertDialog dialogQr) {
        new AlertDialog.Builder(this)
                .setTitle("Finalizar QR Code")
                .setMessage("Tem certeza que deseja finalizar esta chamada? Depois disso, nenhum aluno poderá ler este QR Code.")
                .setPositiveButton("Finalizar", (dialog, which) -> {
                    finalizarQrCode(codigo);
                    dialogQr.dismiss();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void finalizarQrCode(String codigo) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("ativo", 0);

        db.update(
                "qrcodes",
                values,
                "codigo = ?",
                new String[]{codigo}
        );

        db.close();

        Toast.makeText(
                this,
                "QR Code finalizado com sucesso!",
                Toast.LENGTH_LONG
        ).show();
    }

    private Bitmap gerarImagemQrCode(String texto) throws Exception {
        int tamanho = 700;

        BitMatrix bitMatrix = new MultiFormatWriter().encode(
                texto,
                BarcodeFormat.QR_CODE,
                tamanho,
                tamanho
        );

        Bitmap bitmap = Bitmap.createBitmap(
                tamanho,
                tamanho,
                Bitmap.Config.RGB_565
        );

        for (int x = 0; x < tamanho; x++) {
            for (int y = 0; y < tamanho; y++) {
                bitmap.setPixel(
                        x,
                        y,
                        bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE
                );
            }
        }

        return bitmap;
    }

    private void carregarAlunos() {
        containerListaAlunos.removeAllViews();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT nome, curso, rgm FROM alunos ORDER BY nome ASC",
                null
        );

        if (!cursor.moveToFirst()) {
            TextView vazio = new TextView(this);
            vazio.setText("Nenhum aluno cadastrado.");
            vazio.setTextColor(Color.WHITE);
            vazio.setTextSize(16);
            vazio.setPadding(20, 20, 20, 20);

            containerListaAlunos.addView(vazio);

            cursor.close();
            db.close();
            return;
        }

        do {
            String nome = cursor.getString(0);
            String curso = cursor.getString(1);
            String rgm = cursor.getString(2);

            LinearLayout cardAluno = new LinearLayout(this);
            cardAluno.setOrientation(LinearLayout.VERTICAL);
            cardAluno.setPadding(20, 20, 20, 20);
            cardAluno.setBackgroundColor(0xFF1F2937);

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            cardParams.setMargins(0, 0, 0, 20);
            cardAluno.setLayoutParams(cardParams);

            TextView tvAluno = new TextView(this);
            tvAluno.setText(
                    "Nome: " + nome +
                            "\nCurso: " + curso +
                            "\nRGM: " + rgm
            );
            tvAluno.setTextSize(16);
            tvAluno.setTextColor(Color.WHITE);
            tvAluno.setPadding(0, 0, 0, 12);

            Button btnExcluir = new Button(this);
            btnExcluir.setText("Excluir Aluno");
            btnExcluir.setTypeface(null, Typeface.BOLD);
            btnExcluir.setTextColor(Color.WHITE);
            btnExcluir.setBackgroundColor(Color.parseColor("#DC2626"));

            btnExcluir.setOnClickListener(v -> confirmarExclusaoAluno(rgm, nome));

            cardAluno.addView(tvAluno);
            cardAluno.addView(btnExcluir);

            containerListaAlunos.addView(cardAluno);

        } while (cursor.moveToNext());

        cursor.close();
        db.close();
    }

    private void confirmarExclusaoAluno(String rgm, String nome) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir aluno")
                .setMessage("Tem certeza que deseja excluir o aluno " + nome + "?")
                .setPositiveButton("Excluir", (dialog, which) -> excluirAluno(rgm))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void excluirAluno(String rgm) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.delete("chamadas", "rgm = ?", new String[]{rgm});
        db.delete("alunos", "rgm = ?", new String[]{rgm});

        db.close();

        Toast.makeText(this, "Aluno excluído com sucesso", Toast.LENGTH_SHORT).show();

        carregarAlunos();
    }
}