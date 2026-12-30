package com.example.khadma.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class MesReservationsActivity extends AppCompatActivity {

    private static final String TAG = "MesReservationsActivity";

    private long clientId;
    private KhadmaDbHelper dbHelper;
    private ReservationDao reservationDao;
    private ReservationsAdapter adapter;
    private Cursor curseurActuel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_mes_reservations);

        clientId = Long.parseLong(SessionManager.getId(this));

        dbHelper = new KhadmaDbHelper(this);
        reservationDao = new ReservationDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_mes_reservations);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adapter = new ReservationsAdapter(this, null);

        ListView liste = findViewById(R.id.liste_mes_reservations);
        liste.setAdapter(adapter);

        findViewById(R.id.btn_mes_reservations_reessayer).setOnClickListener(v -> chargerReservations());

        chargerReservations();
    }

    @Override
    protected void onResume() {
        super.onResume();
        chargerReservations();
    }

    private void chargerReservations() {
        findViewById(R.id.progress_mes_reservations).setVisibility(View.VISIBLE);
        findViewById(R.id.liste_mes_reservations).setVisibility(View.GONE);
        findViewById(R.id.layout_mes_reservations_vide).setVisibility(View.GONE);
        findViewById(R.id.layout_mes_reservations_erreur).setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = reservationDao.listerParClient(clientId);
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    if (curseur.getCount() == 0) {
                        findViewById(R.id.liste_mes_reservations).setVisibility(View.GONE);
                        findViewById(R.id.layout_mes_reservations_vide).setVisibility(View.VISIBLE);
                    } else {
                        findViewById(R.id.liste_mes_reservations).setVisibility(View.VISIBLE);
                        findViewById(R.id.layout_mes_reservations_vide).setVisibility(View.GONE);
                    }
                    findViewById(R.id.progress_mes_reservations).setVisibility(View.GONE);
                    findViewById(R.id.layout_mes_reservations_erreur).setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement reservations", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_mes_reservations).setVisibility(View.GONE);
                    findViewById(R.id.liste_mes_reservations).setVisibility(View.GONE);
                    findViewById(R.id.layout_mes_reservations_vide).setVisibility(View.GONE);
                    findViewById(R.id.layout_mes_reservations_erreur).setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void confirmerAnnulation(final long reservationId) {
        Cursor curseur = reservationDao.trouverParId(reservationId);
        try {
            if (!curseur.moveToFirst()) {
                return;
            }
            String statut = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_STATUT));
            if (KhadmaContract.STATUT_ANNULEE.equals(statut)) {
                Toast.makeText(this, "Cette réservation est déjà annulée.", Toast.LENGTH_SHORT).show();
                return;
            }

            new AlertDialog.Builder(this)
                    .setTitle(R.string.khadma_dialog_annulation_titre)
                    .setMessage(R.string.khadma_dialog_annulation_message)
                    .setPositiveButton(R.string.btn_deconnecter, (dialog, which) -> {
                        annulerReservation(reservationId);
                    })
                    .setNegativeButton(R.string.btn_annuler, null)
                    .show();
        } finally {
            curseur.close();
        }
    }

    private void annulerReservation(final long reservationId) {
        new Thread(() -> {
            try {
                int lignes = reservationDao.modifierStatut(reservationId, KhadmaContract.STATUT_ANNULEE);
                if (lignes > 0) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, R.string.khadma_msg_reservation_annulee, Toast.LENGTH_SHORT).show();
                        chargerReservations();
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec annulation reservation", e);
                runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void ouvrirMessagerie(long reservationId, long providerId) {
        Intent intent = new Intent(MesReservationsActivity.this, MessagerieActivity.class);
        intent.putExtra(IntentKeys.EXTRA_RESERVATION_ID, reservationId);
        intent.putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, providerId);
        startActivity(intent);
    }

    private void ouvrirAvis(long reservationId, long providerId) {
        Intent intent = new Intent(MesReservationsActivity.this, AvisActivity.class);
        intent.putExtra(IntentKeys.EXTRA_RESERVATION_ID, reservationId);
        intent.putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, providerId);
        Cursor curseurPrestataire = new PrestataireDao(dbHelper).trouverParId(providerId);
        try {
            if (curseurPrestataire.moveToFirst()) {
                intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_NOM, curseurPrestataire.getString(
                        curseurPrestataire.getColumnIndexOrThrow(KhadmaContract.COL_NOM)));
            }
        } finally {
            curseurPrestataire.close();
        }
        startActivity(intent);
    }

    private static class ReservationsAdapter extends SimpleCursorAdapter {

        private final Context context;
        private final MesReservationsActivity activity;

        public ReservationsAdapter(Context context, Cursor c) {
            super(context, R.layout.item_mes_reservations, c,
                    new String[]{
                            "nom_prestataire",
                            KhadmaContract.COL_METIER,
                            KhadmaContract.COL_DATE_RESERVATION,
                            KhadmaContract.COL_HEURE_DEBUT,
                            KhadmaContract.COL_HEURE_FIN,
                            KhadmaContract.COL_ADRESSE,
                            KhadmaContract.COL_STATUT
                    },
                    new int[]{
                            R.id.tv_item_mes_reservations_prestataire,
                            R.id.tv_item_mes_reservations_prestataire,
                            R.id.tv_item_mes_reservations_datetime,
                            R.id.tv_item_mes_reservations_datetime,
                            R.id.tv_item_mes_reservations_datetime,
                            R.id.tv_item_mes_reservations_datetime,
                            R.id.tv_item_mes_reservations_statut
                    }, 0);
            this.context = context;
            this.activity = (MesReservationsActivity) context;

            setViewBinder((view, cursor, columnIndex) -> {
                if (view.getId() == R.id.tv_item_mes_reservations_prestataire) {
                    String nom = cursor.getString(cursor.getColumnIndexOrThrow("nom_prestataire"));
                    String metier = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_METIER));
                    ((TextView) view).setText(metier == null || metier.isEmpty() ? nom : nom + " — " + metier);
                    return true;
                }
                if (view.getId() == R.id.tv_item_mes_reservations_datetime) {
                    String date = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_DATE_RESERVATION));
                    String hDebut = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
                    String hFin = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));
                    String adresse = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_ADRESSE));
                    String suffixe = adresse == null || adresse.isEmpty() ? "" : " — " + adresse;
                    ((TextView) view).setText(date + " de " + hDebut + " à " + hFin + suffixe);
                    return true;
                }
                return false;
            });
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = super.getView(position, convertView, parent);
            Cursor cursor = getCursor();
            if (cursor != null && cursor.moveToPosition(position)) {
                long reservationId = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
                long providerId = cursor.getLong(cursor.getColumnIndexOrThrow(KhadmaContract.COL_PRESTATAIRE_ID));
                String statut = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_STATUT));

                Button btnMessage = view.findViewById(R.id.btn_item_mes_reservations_message);
                Button btnAvis = view.findViewById(R.id.btn_item_mes_reservations_avis);
                Button btnAnnuler = view.findViewById(R.id.btn_item_mes_reservations_annuler);

                btnMessage.setOnClickListener(v -> activity.ouvrirMessagerie(reservationId, providerId));
                btnAvis.setOnClickListener(v -> activity.ouvrirAvis(reservationId, providerId));
                boolean dejaAnnulee = KhadmaContract.STATUT_ANNULEE.equals(statut);
                btnAnnuler.setEnabled(!dejaAnnulee);
                btnAnnuler.setOnClickListener(v -> activity.confirmerAnnulation(reservationId));

                TextView tvStatut = view.findViewById(R.id.tv_item_mes_reservations_statut);
                tvStatut.setText(context.getString(R.string.khadma_item_reservation_statut_format,
                        libelleStatutReservation(statut)));
            }
            return view;
        }

        private String libelleStatutReservation(String statut) {
            switch (statut) {
                case KhadmaContract.STATUT_EN_ATTENTE:
                    return context.getString(R.string.statut_en_attente_display);
                case KhadmaContract.STATUT_ACCEPTEE:
                    return context.getString(R.string.statut_confirmee_display);
                case KhadmaContract.STATUT_TERMINEE:
                    return context.getString(R.string.statut_terminee_display);
                case KhadmaContract.STATUT_ANNULEE:
                    return context.getString(R.string.statut_annulee_display);
                case KhadmaContract.STATUT_REFUSEE:
                    return context.getString(R.string.statut_annulee_display);
                default:
                    return statut;
            }
        }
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
    protected void onDestroy() {
        if (curseurActuel != null) {
            curseurActuel.close();
        }
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
