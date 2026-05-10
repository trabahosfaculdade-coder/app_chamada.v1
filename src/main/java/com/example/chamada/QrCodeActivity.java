package com.example.chamada;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class QrCodeActivity extends AppCompatActivity {

    DatabaseHelper dbHelper;
    String rgmAluno;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        dbHelper = new DatabaseHelper(this);
        rgmAluno = getIntent().getStringExtra("rgm");

        if (rgmAluno == null || rgmAluno.isEmpty()) {
            Toast.makeText(this, "RGM não recebido", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        abrirLeitorQrCode();
    }

    private void abrirLeitorQrCode() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Aponte para o QR Code da chamada");
        options.setBeepEnabled(true);
        options.setOrientationLocked(false);
        options.setBarcodeImageEnabled(true);

        leitorQrCode.launch(options);
    }

    private final androidx.activity.result.ActivityResultLauncher<ScanOptions> leitorQrCode =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() == null) {
                    Toast.makeText(this, "Leitura cancelada", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    registrarChamada(result.getContents());
                }
            });

    private void registrarChamada(String qrCode) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Cursor qrAtivo = db.rawQuery(
                "SELECT ativo FROM qrcodes WHERE codigo = ?",
                new String[]{qrCode}
        );

        if (!qrAtivo.moveToFirst()) {
            Toast.makeText(this, "QR Code inválido.", Toast.LENGTH_LONG).show();
            qrAtivo.close();
            db.close();
            finish();
            return;
        }

        int ativo = qrAtivo.getInt(0);
        qrAtivo.close();

        if (ativo == 0) {
            Toast.makeText(
                    this,
                    "Esta chamada foi encerrada. QR Code finalizado.",
                    Toast.LENGTH_LONG
            ).show();

            db.close();
            finish();
            return;
        }

        Cursor aluno = db.rawQuery(
                "SELECT * FROM alunos WHERE rgm = ?",
                new String[]{rgmAluno}
        );

        if (!aluno.moveToFirst()) {
            Toast.makeText(this, "Aluno não cadastrado", Toast.LENGTH_LONG).show();
            aluno.close();
            db.close();
            finish();
            return;
        }

        aluno.close();

        String dataHoje = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());

        String horarioAtual = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                .format(new Date());

        Cursor chamadaAberta = db.rawQuery(
                "SELECT * FROM chamadas WHERE rgm = ? AND qr_code = ? AND data = ? AND saida IS NULL",
                new String[]{rgmAluno, qrCode, dataHoje}
        );

        if (chamadaAberta.moveToFirst()) {
            int id = chamadaAberta.getInt(chamadaAberta.getColumnIndexOrThrow("id"));

            ContentValues values = new ContentValues();
            values.put("saida", horarioAtual);
            values.put("status", "PRESENTE");

            db.update("chamadas", values, "id = ?", new String[]{String.valueOf(id)});

            Toast.makeText(
                    this,
                    "Saída registrada! Presença confirmada.",
                    Toast.LENGTH_LONG
            ).show();

        } else {
            Cursor chamadaFinalizada = db.rawQuery(
                    "SELECT * FROM chamadas WHERE rgm = ? AND qr_code = ? AND data = ? AND status = ?",
                    new String[]{rgmAluno, qrCode, dataHoje, "PRESENTE"}
            );

            if (chamadaFinalizada.moveToFirst()) {
                Toast.makeText(
                        this,
                        "Sua presença já foi confirmada nessa chamada.",
                        Toast.LENGTH_LONG
                ).show();

                chamadaFinalizada.close();
                chamadaAberta.close();
                db.close();
                finish();
                return;
            }

            chamadaFinalizada.close();

            ContentValues values = new ContentValues();
            values.put("rgm", rgmAluno);
            values.put("qr_code", qrCode);
            values.put("entrada", horarioAtual);
            values.putNull("saida");
            values.put("data", dataHoje);
            values.put("status", "EM_AULA");

            db.insert("chamadas", null, values);

            Toast.makeText(
                    this,
                    "Entrada registrada! Leia novamente na saída para confirmar presença.",
                    Toast.LENGTH_LONG
            ).show();
        }

        chamadaAberta.close();
        db.close();
        finish();
    }
}