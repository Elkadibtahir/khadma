package com.example.khadma.ui;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.util.IntentKeys;

public class ProviderDetailActivity extends AppCompatActivity {

    private static final String TAG = "ProviderDetailActivity";

    private Toolbar toolbar;
    private TextView tvNom;
    private TextView tvNote;
    private TextView tvMetier;
    private TextView tvVille;
    private TextView tvZone;
    private TextView tvTelephone;
    private TextView tvEmail;
    private TextView tvDescription;
    private Button btnAppeler;
    private Button btnReserver;

    private KhadmaDbHelper dbHelper;
    private String telephonePrestataire;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_provider_detail);

        dbHelper = new KhadmaDbHelper(this);

        toolbar = findViewById(R.id.toolbar);
        tvNom = findViewById(R.id.tv_detail_nom);
        tvNote = findViewById(R.id.tv_detail_note);
        tvMetier = findViewById(R.id.tv_detail_metier);
        tvVille = findViewById(R.id.tv_detail_ville);
        tvZone = findViewById(R.id.tv_detail_zone);
        tvTelephone = findViewById(R.id.tv_detail_telephone);
        tvEmail = findViewById(R.id.tv_detail_email);
        tvDescription = findViewById(R.id.tv_detail_description);
        btnAppeler = findViewById(R.id.btn_detail_appeler);
        btnReserver = findViewById(R.id.btn_detail_reserver);
        btnReserver.setOnClickListener(v -> startActivity(
                new Intent(ProviderDetailActivity.this, ReservationActivity.class)));

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_provider_detail);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        long prestataireId = getIntent().getLongExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, -1L);
        if (prestataireId == -1L) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Prestataire prestataire = chargerPrestataire(prestataireId);
        if (prestataire == null) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        afficherPrestataire(prestataire);
    }

    private Prestataire chargerPrestataire(long prestataireId) {
        PrestataireDao prestataireDao = new PrestataireDao(dbHelper);
        Cursor cursor = prestataireDao.trouverParId(prestataireId);
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            Prestataire prestataire = new Prestataire();
            prestataire.setId(cursor.getLong(cursor.getColumnIndexOrThrow("_id")));
            prestataire.setUtilisateurId(cursor.getLong(
                    cursor.getColumnIndexOrThrow(KhadmaContract.COL_UTILISATEUR_ID)));
            prestataire.setNom(lireTexte(cursor, KhadmaContract.COL_NOM));
            prestataire.setEmail(lireTexte(cursor, KhadmaContract.COL_EMAIL));
            prestataire.setTelephone(lireTexte(cursor, KhadmaContract.COL_TELEPHONE));
            prestataire.setVille(lireTexte(cursor, KhadmaContract.COL_VILLE));
            prestataire.setMetier(lireTexte(cursor, KhadmaContract.COL_METIER));
            prestataire.setDescription(lireTexte(cursor, KhadmaContract.COL_DESCRIPTION));
            prestataire.setZoneIntervention(lireTexte(cursor, KhadmaContract.COL_ZONE_INTERVENTION));
            prestataire.setNoteMoyenne(cursor.getDouble(
                    cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOTE_MOYENNE)));
            prestataire.setNombreAvis(cursor.getInt(
                    cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOMBRE_AVIS)));
            prestataire.setLatitude(lireDouble(cursor, KhadmaContract.COL_LATITUDE));
            prestataire.setLongitude(lireDouble(cursor, KhadmaContract.COL_LONGITUDE));
            return prestataire;
        } finally {
            cursor.close();
        }
    }

    private String lireTexte(Cursor cursor, String colonne) {
        int index = cursor.getColumnIndexOrThrow(colonne);
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    private Double lireDouble(Cursor cursor, String colonne) {
        int index = cursor.getColumnIndexOrThrow(colonne);
        return cursor.isNull(index) ? null : cursor.getDouble(index);
    }

    private void afficherPrestataire(Prestataire prestataire) {
        tvNom.setText(valeurOuInconnue(prestataire.getNom()));
        if (prestataire.getNombreAvis() > 0) {
            tvNote.setText(getString(R.string.detail_note_format,
                    prestataire.getNoteMoyenne(), prestataire.getNombreAvis()));
        } else {
            tvNote.setText(R.string.detail_nouveau);
        }
        tvMetier.setText(getString(R.string.detail_metier_format,
                valeurOuInconnue(prestataire.getMetier())));
        tvVille.setText(getString(R.string.detail_ville_format,
                valeurOuInconnue(prestataire.getVille())));
        tvZone.setText(getString(R.string.detail_zone_format,
                valeurOuInconnue(prestataire.getZoneIntervention())));
        tvTelephone.setText(getString(R.string.detail_telephone_format,
                valeurOuInconnue(prestataire.getTelephone())));
        tvEmail.setText(getString(R.string.detail_email_format,
                valeurOuInconnue(prestataire.getEmail())));
        tvDescription.setText(valeurOuInconnue(prestataire.getDescription()));
        telephonePrestataire = prestataire.getTelephone();
        btnAppeler.setOnClickListener(v -> appelerPrestataire());
    }

    private void appelerPrestataire() {
        if (telephonePrestataire == null || telephonePrestataire.trim().isEmpty()) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + telephonePrestataire));
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
        }
    }

    private String valeurOuInconnue(String valeur) {
        return TextUtils.isEmpty(valeur) ? getString(R.string.valeur_inconnue) : valeur;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
