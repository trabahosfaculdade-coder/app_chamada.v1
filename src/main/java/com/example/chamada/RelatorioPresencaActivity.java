package com.example.chamada;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class RelatorioPresencaActivity extends AppCompatActivity {

    ImageButton btnVoltar;
    ProgressBar progressPresenca;

    TextView txtPorcentagemCentro;
    TextView txtDataRelatorio;
    TextView txtTotalAlunos;
    TextView txtPresentes;
    TextView txtAusentes;
    TextView txtListaPresentes;
    TextView txtListaAusentes;

    LinearLayout containerChamadasDoDia;

    Button btnSelecionarData;
    Button btnCompartilharRelatorio;

    DatabaseHelper dbHelper;

    String dataSelecionada;
    String textoCompartilhar = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_relatorio_presenca);

        dbHelper = new DatabaseHelper(this);

        btnVoltar = findViewById(R.id.btnVoltarRelatorio);
        progressPresenca = findViewById(R.id.progressPresenca);
        txtPorcentagemCentro = findViewById(R.id.txtPorcentagemCentro);

        txtDataRelatorio = findViewById(R.id.txtDataRelatorio);
        txtTotalAlunos = findViewById(R.id.txtTotalAlunos);
        txtPresentes = findViewById(R.id.txtPresentes);
        txtAusentes = findViewById(R.id.txtAusentes);
        txtListaPresentes = findViewById(R.id.txtListaPresentes);
        txtListaAusentes = findViewById(R.id.txtListaAusentes);

        containerChamadasDoDia = findViewById(R.id.containerChamadasDoDia);

        btnSelecionarData = findViewById(R.id.btnSelecionarData);
        btnCompartilharRelatorio = findViewById(R.id.btnCompartilharRelatorio);

        dataSelecionada = pegarDataHoje();

        btnVoltar.setOnClickListener(v -> finish());
        btnSelecionarData.setOnClickListener(v -> abrirSeletorData());
        btnCompartilharRelatorio.setOnClickListener(v -> compartilharRelatorio());

        carregarRelatorio();
    }

    private String pegarDataHoje() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Calendar.getInstance().getTime());
    }

    private String formatarDataBrasil(String dataBanco) {
        try {
            SimpleDateFormat entrada = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat saida = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            return saida.format(entrada.parse(dataBanco));
        } catch (Exception e) {
            return dataBanco;
        }
    }

    private int limitarPorcentagem(int valor) {
        if (valor < 0) return 0;
        if (valor > 100) return 100;
        return valor;
    }

    private void abrirSeletorData() {
        Calendar calendario = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar data = Calendar.getInstance();
                    data.set(year, month, dayOfMonth);

                    dataSelecionada = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            .format(data.getTime());

                    carregarRelatorio();
                },
                calendario.get(Calendar.YEAR),
                calendario.get(Calendar.MONTH),
                calendario.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    private void carregarRelatorio() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        txtDataRelatorio.setText("Data: " + formatarDataBrasil(dataSelecionada));

        int totalAlunos = contarTotalAlunos(db);
        int presentes = contarPresentes(db, dataSelecionada);
        int pendentes = contarPendentes(db, dataSelecionada);

        int usadosNoGrafico = presentes + pendentes;

        if (usadosNoGrafico > totalAlunos) {
            usadosNoGrafico = totalAlunos;
        }

        int ausentes = totalAlunos - usadosNoGrafico;

        if (ausentes < 0) {
            ausentes = 0;
        }

        int porcentagem = totalAlunos == 0 ? 0 : (usadosNoGrafico * 100 / totalAlunos);
        porcentagem = limitarPorcentagem(porcentagem);

        progressPresenca.setMax(100);
        progressPresenca.setProgress(porcentagem);
        txtPorcentagemCentro.setText(porcentagem + "%");

        txtTotalAlunos.setText(totalAlunos + "\nAlunos");
        txtPresentes.setText(presentes + "\nPresentes");
        txtAusentes.setText(ausentes + "\nAusentes");

        String listaPresentes = listarPresentes(db, dataSelecionada);
        String listaPendentes = listarPendentes(db, dataSelecionada);
        String listaAusentes = listarAusentes(db, dataSelecionada);

        txtListaPresentes.setText(listaPresentes + "\n\n🕒 PENDENTES:\n" + listaPendentes);
        txtListaAusentes.setText(listaAusentes);

        String textoChamadas = carregarChamadasDoDia(db, dataSelecionada);

        textoCompartilhar =
                "RELATÓRIO DE PRESENÇA\n\n" +
                        "Data: " + formatarDataBrasil(dataSelecionada) + "\n\n" +
                        "Total de alunos: " + totalAlunos + "\n" +
                        "Presentes confirmados: " + presentes + "\n" +
                        "Pendentes: " + pendentes + "\n" +
                        "Ausentes: " + ausentes + "\n" +
                        "Gráfico geral: " + porcentagem + "%\n\n" +
                        "CHAMADAS DO DIA:\n" +
                        textoChamadas + "\n\n" +
                        "ALUNOS PRESENTES CONFIRMADOS:\n" +
                        listaPresentes + "\n\n" +
                        "ALUNOS PENDENTES:\n" +
                        listaPendentes + "\n\n" +
                        "ALUNOS AUSENTES:\n" +
                        listaAusentes;

        db.close();
    }

    private int contarTotalAlunos(SQLiteDatabase db) {
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM alunos", null);

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    private int contarPresentes(SQLiteDatabase db, String data) {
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

    private int contarPendentes(SQLiteDatabase db, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(DISTINCT rgm) FROM chamadas WHERE data = ? AND status = ?",
                new String[]{data, "EM_AULA"}
        );

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    private String listarPresentes(SQLiteDatabase db, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT alunos.nome, alunos.rgm, alunos.curso, chamadas.entrada, chamadas.saida " +
                        "FROM alunos " +
                        "INNER JOIN chamadas ON alunos.rgm = chamadas.rgm " +
                        "WHERE chamadas.data = ? AND chamadas.status = ? " +
                        "ORDER BY alunos.nome ASC",
                new String[]{data, "PRESENTE"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            lista.append("✅ ")
                    .append(cursor.getString(0))
                    .append("\nRGM: ")
                    .append(cursor.getString(1))
                    .append(" | Curso: ")
                    .append(cursor.getString(2))
                    .append("\nEntrada: ")
                    .append(cursor.getString(3))
                    .append("\nSaída: ")
                    .append(cursor.getString(4))
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno presente confirmado nessa data.";
        }

        return lista.toString();
    }

    private String listarPendentes(SQLiteDatabase db, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT alunos.nome, alunos.rgm, alunos.curso, chamadas.entrada " +
                        "FROM alunos " +
                        "INNER JOIN chamadas ON alunos.rgm = chamadas.rgm " +
                        "WHERE chamadas.data = ? AND chamadas.status = ? " +
                        "ORDER BY alunos.nome ASC",
                new String[]{data, "EM_AULA"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            lista.append("🕒 ")
                    .append(cursor.getString(0))
                    .append("\nRGM: ")
                    .append(cursor.getString(1))
                    .append(" | Curso: ")
                    .append(cursor.getString(2))
                    .append("\nEntrada: ")
                    .append(cursor.getString(3))
                    .append("\nSaída: Aguardando segunda leitura")
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno pendente nessa data.";
        }

        return lista.toString();
    }

    private String listarAusentes(SQLiteDatabase db, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT nome, rgm, curso FROM alunos " +
                        "WHERE rgm NOT IN (" +
                        "SELECT rgm FROM chamadas WHERE data = ? AND (status = ? OR status = ?)" +
                        ") " +
                        "ORDER BY nome ASC",
                new String[]{data, "PRESENTE", "EM_AULA"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            lista.append("❌ ")
                    .append(cursor.getString(0))
                    .append("\nRGM: ")
                    .append(cursor.getString(1))
                    .append(" | Curso: ")
                    .append(cursor.getString(2))
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno ausente nessa data.";
        }

        return lista.toString();
    }

    private String carregarChamadasDoDia(SQLiteDatabase db, String data) {
        containerChamadasDoDia.removeAllViews();

        Cursor cursor = db.rawQuery(
                "SELECT DISTINCT chamadas.qr_code, qrcodes.nome_qrcode " +
                        "FROM chamadas " +
                        "LEFT JOIN qrcodes ON chamadas.qr_code = qrcodes.codigo " +
                        "WHERE chamadas.data = ? " +
                        "ORDER BY qrcodes.nome_qrcode ASC",
                new String[]{data}
        );

        StringBuilder textoTodasChamadas = new StringBuilder();

        if (!cursor.moveToFirst()) {
            TextView vazio = criarTexto("Nenhuma chamada encontrada nessa data.");
            containerChamadasDoDia.addView(vazio);
            cursor.close();
            return "Nenhuma chamada encontrada nessa data.";
        }

        do {
            String codigoQr = cursor.getString(0);
            String nomeChamada = cursor.getString(1);

            if (nomeChamada == null || nomeChamada.trim().isEmpty()) {
                nomeChamada = "Chamada sem nome";
            }

            int totalAlunos = contarTotalAlunos(db);
            int presentes = contarPresentesPorQr(db, codigoQr, data);
            int pendentes = contarPendentesPorQr(db, codigoQr, data);

            int usadosNoGrafico = presentes + pendentes;

            if (usadosNoGrafico > totalAlunos) {
                usadosNoGrafico = totalAlunos;
            }

            int ausentes = totalAlunos - usadosNoGrafico;

            if (ausentes < 0) {
                ausentes = 0;
            }

            int porcentagem = totalAlunos == 0 ? 0 : (usadosNoGrafico * 100 / totalAlunos);
            porcentagem = limitarPorcentagem(porcentagem);

            String presentesLista = listarPresentesPorQr(db, codigoQr, data);
            String pendentesLista = listarPendentesPorQr(db, codigoQr, data);
            String ausentesLista = listarAusentesPorQr(db, codigoQr, data);

            LinearLayout cardLayout = new LinearLayout(this);
            cardLayout.setOrientation(LinearLayout.VERTICAL);
            cardLayout.setBackgroundResource(R.drawable.card_relatorio_bg);
            cardLayout.setPadding(28, 28, 28, 28);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 28);
            cardLayout.setLayoutParams(cardParams);

            TextView titulo = criarTexto("📌 " + nomeChamada);
            titulo.setTextSize(22);
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextColor(Color.parseColor("#00E5FF"));
            titulo.setPadding(0, 0, 0, 18);

            FrameLayout graficoCircular = new FrameLayout(this);

            LinearLayout.LayoutParams frameParams = new LinearLayout.LayoutParams(240, 240);
            frameParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
            frameParams.setMargins(0, 15, 0, 15);
            graficoCircular.setLayoutParams(frameParams);

            ProgressBar progressChamada = new ProgressBar(
                    this,
                    null,
                    android.R.attr.progressBarStyleHorizontal
            );

            progressChamada.setMax(100);
            progressChamada.setProgress(porcentagem);
            progressChamada.setProgressDrawable(getResources().getDrawable(R.drawable.progresso_circular));
            progressChamada.setRotation(-90);

            FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(240, 240);
            progressChamada.setLayoutParams(progressParams);

            TextView txtPorcentagemChamada = new TextView(this);
            txtPorcentagemChamada.setText(porcentagem + "%");
            txtPorcentagemChamada.setTextColor(Color.parseColor("#00E5FF"));
            txtPorcentagemChamada.setTextSize(22);
            txtPorcentagemChamada.setTypeface(null, Typeface.BOLD);
            txtPorcentagemChamada.setGravity(android.view.Gravity.CENTER);

            FrameLayout.LayoutParams textParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
            );
            txtPorcentagemChamada.setLayoutParams(textParams);

            graficoCircular.addView(progressChamada);
            graficoCircular.addView(txtPorcentagemChamada);

            TextView resumo = criarTexto(
                    "Total de alunos: " + totalAlunos + "\n" +
                            "Presentes confirmados: " + presentes + "\n" +
                            "Pendentes: " + pendentes + "\n" +
                            "Ausentes: " + ausentes + "\n\n" +
                            "✅ Presentes confirmados:\n" +
                            presentesLista + "\n\n" +
                            "🕒 Pendentes:\n" +
                            pendentesLista + "\n\n" +
                            "❌ Ausentes:\n" +
                            ausentesLista
            );

            resumo.setTextSize(15);
            resumo.setPadding(0, 18, 0, 0);

            cardLayout.addView(titulo);
            cardLayout.addView(graficoCircular);
            cardLayout.addView(resumo);

            containerChamadasDoDia.addView(cardLayout);

            textoTodasChamadas
                    .append(nomeChamada)
                    .append("\nPresentes: ")
                    .append(presentes)
                    .append("\nPendentes: ")
                    .append(pendentes)
                    .append("\nAusentes: ")
                    .append(ausentes)
                    .append("\nGráfico: ")
                    .append(porcentagem)
                    .append("%\n\n");

        } while (cursor.moveToNext());

        cursor.close();

        return textoTodasChamadas.toString();
    }

    private int contarPresentesPorQr(SQLiteDatabase db, String qrCode, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(DISTINCT rgm) FROM chamadas WHERE qr_code = ? AND data = ? AND status = ?",
                new String[]{qrCode, data, "PRESENTE"}
        );

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    private int contarPendentesPorQr(SQLiteDatabase db, String qrCode, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(DISTINCT rgm) FROM chamadas WHERE qr_code = ? AND data = ? AND status = ?",
                new String[]{qrCode, data, "EM_AULA"}
        );

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    private String listarPresentesPorQr(SQLiteDatabase db, String qrCode, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT alunos.nome, alunos.rgm, alunos.curso, chamadas.entrada, chamadas.saida " +
                        "FROM alunos " +
                        "INNER JOIN chamadas ON alunos.rgm = chamadas.rgm " +
                        "WHERE chamadas.qr_code = ? AND chamadas.data = ? AND chamadas.status = ? " +
                        "ORDER BY alunos.nome ASC",
                new String[]{qrCode, data, "PRESENTE"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            lista.append("• ")
                    .append(cursor.getString(0))
                    .append("\nRGM: ")
                    .append(cursor.getString(1))
                    .append(" | Curso: ")
                    .append(cursor.getString(2))
                    .append("\nEntrada: ")
                    .append(cursor.getString(3))
                    .append("\nSaída: ")
                    .append(cursor.getString(4))
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno confirmou presença.";
        }

        return lista.toString();
    }

    private String listarPendentesPorQr(SQLiteDatabase db, String qrCode, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT alunos.nome, alunos.rgm, alunos.curso, chamadas.entrada " +
                        "FROM alunos " +
                        "INNER JOIN chamadas ON alunos.rgm = chamadas.rgm " +
                        "WHERE chamadas.qr_code = ? AND chamadas.data = ? AND chamadas.status = ? " +
                        "ORDER BY alunos.nome ASC",
                new String[]{qrCode, data, "EM_AULA"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            lista.append("• ")
                    .append(cursor.getString(0))
                    .append("\nRGM: ")
                    .append(cursor.getString(1))
                    .append(" | Curso: ")
                    .append(cursor.getString(2))
                    .append("\nEntrada: ")
                    .append(cursor.getString(3))
                    .append("\nSaída: Aguardando segunda leitura")
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno pendente.";
        }

        return lista.toString();
    }

    private String listarAusentesPorQr(SQLiteDatabase db, String qrCode, String data) {
        Cursor cursor = db.rawQuery(
                "SELECT nome, rgm, curso FROM alunos " +
                        "WHERE rgm NOT IN (" +
                        "SELECT rgm FROM chamadas WHERE qr_code = ? AND data = ? AND (status = ? OR status = ?)" +
                        ") " +
                        "ORDER BY nome ASC",
                new String[]{qrCode, data, "PRESENTE", "EM_AULA"}
        );

        StringBuilder lista = new StringBuilder();

        while (cursor.moveToNext()) {
            lista.append("• ")
                    .append(cursor.getString(0))
                    .append("\nRGM: ")
                    .append(cursor.getString(1))
                    .append(" | Curso: ")
                    .append(cursor.getString(2))
                    .append("\n\n");
        }

        cursor.close();

        if (lista.length() == 0) {
            return "Nenhum aluno ausente.";
        }

        return lista.toString();
    }

    private TextView criarTexto(String texto) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(16);
        return tv;
    }

    private void compartilharRelatorio() {
        if (textoCompartilhar == null || textoCompartilhar.trim().isEmpty()) {
            Toast.makeText(this, "Nenhum relatório para compartilhar.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "Relatório de Presença");
        intent.putExtra(Intent.EXTRA_TEXT, textoCompartilhar);

        startActivity(Intent.createChooser(intent, "Compartilhar relatório"));
    }
}