package com.example.chamada;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String NOME_BANCO = "chamada_qrcode.db";
    private static final int VERSAO_BANCO = 4;

    public DatabaseHelper(Context context) {
        super(context, NOME_BANCO, null, VERSAO_BANCO);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE alunos (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nome TEXT NOT NULL, " +
                "curso TEXT NOT NULL, " +
                "rgm TEXT NOT NULL UNIQUE)");

        db.execSQL("CREATE TABLE chamadas (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "rgm TEXT NOT NULL, " +
                "qr_code TEXT NOT NULL, " +
                "entrada TEXT, " +
                "saida TEXT, " +
                "data TEXT, " +
                "status TEXT)");

        db.execSQL("CREATE TABLE qrcodes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nome_qrcode TEXT NOT NULL DEFAULT 'QR Code sem nome', " +
                "codigo TEXT NOT NULL, " +
                "data_criacao TEXT, " +
                "ativo INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE qrcodes ADD COLUMN nome_qrcode TEXT DEFAULT 'QR Code sem nome'");
            } catch (Exception ignored) {}
        }

        if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE chamadas ADD COLUMN data TEXT");
            } catch (Exception ignored) {}
        }
    }

    public int contarTotalAlunos() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM alunos", null);

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    public int contarPresentesPorData(String data) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(DISTINCT rgm) FROM chamadas WHERE data = ? AND status = ?",
                new String[]{data, "PRESENTE"}
        );

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    public String listarPresentesPorData(String data) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT alunos.nome, alunos.rgm, alunos.curso " +
                        "FROM alunos " +
                        "INNER JOIN chamadas ON alunos.rgm = chamadas.rgm " +
                        "WHERE chamadas.data = ? AND chamadas.status = ? " +
                        "GROUP BY alunos.rgm " +
                        "ORDER BY alunos.nome ASC",
                new String[]{data, "PRESENTE"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            String nome = cursor.getString(0);
            String rgm = cursor.getString(1);
            String curso = cursor.getString(2);

            lista.append("✅ ")
                    .append(nome)
                    .append("\nRGM: ")
                    .append(rgm)
                    .append(" | Curso: ")
                    .append(curso)
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno presente.";
        }

        return lista.toString();
    }

    public String listarAusentesPorData(String data) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT nome, rgm, curso FROM alunos " +
                        "WHERE rgm NOT IN (" +
                        "SELECT rgm FROM chamadas WHERE data = ? AND status = ?" +
                        ") " +
                        "ORDER BY nome ASC",
                new String[]{data, "PRESENTE"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            String nome = cursor.getString(0);
            String rgm = cursor.getString(1);
            String curso = cursor.getString(2);

            lista.append("❌ ")
                    .append(nome)
                    .append("\nRGM: ")
                    .append(rgm)
                    .append(" | Curso: ")
                    .append(curso)
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno ausente.";
        }

        return lista.toString();
    }
}