package com.example.khadma.ui;

import android.app.AlertDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.DisponibiliteDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.util.SessionManager;

public class ReservationActivity extends AppCompatActivity {

    private static final String TAG = "ReservationActivity";

    private long clientId;
    private KhadmaDbHelper dbHelper;
    private ReservationDao reservationDao;
    private DisponibiliteDao disponibiliteDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_reservation);

        clientId = Long.parseLong(SessionManager.getId(this));

        dbHelper = new KhadmaDbHelper(this);
        reservationDao = new ReservationDao(dbHelper);
        disponibiliteDao = new DisponibiliteDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_reservation);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        String[] from = {
                "nom_prestataire",
                KhadmaContract.COL_METIER,
                KhadmaContract.COL_DATE,
                KhadmaContract.COL_HEURE_DEBUT,
                KhadmaContract.COL_HEURE_FIN,
                "ville_prestataire",
                "_id"
        };
        int[] to = {
                R.id.tv_item_reservation_prestataire,
                R.id.tv_item_reservation_prestataire,
                R.id.tv_item_reservation_datetime,
                R.id.tv_item_reservation_datetime,
                R.id.tv_item_reservation_datetime,
                R.id.tv_item_reservation_ville,
                R.id.tv_item_reservation_prestataire
        };

        adapter = new SimpleCursorAdapter(
                this,
                R.layout.item_reservation,
                null,
                from,
                to,
                0
        );
        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                if (view.getId() == R.id.tv_item_reservation_prestataire) {
                    String nom = cursor.getString(cursor.getColumnIndexOrThrow("nom_prestataire"));
                    String metier = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_METIER));
                    ((TextView) view).setText(metier == null || metier.isEmpty() ? nom : nom + " — " + metier);
                    return true;
                }
                if (view.getId() == R.id.tv_item_reservation_datetime) {
                    String date = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_DATE));
                    String hDebut = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
                    String hFin = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));
                    ((TextView) view).setText(date + " de " + hDebut + " à " + hFin);
                    return true;
                }
                if (view.getId() == R.id.tv_item_reservation_ville) {
                    String ville = cursor.getString(cursor.getColumnIndexOrThrow("ville_prestataire"));
                    ((TextView) view).setText(ville);
                    return true;
                }
                return false;
            }
        });

        ListView liste = findViewById(R.id.liste_reservations_disponibles);
        liste.setAdapter(adapter);

        liste.setOnItemClickListener((parent, view, position, id) -> {
            confirmerReservation(id);
        });

        findViewById(R.id.btn_reservation_reessayer).setOnClickListener(v -> chargerCreneaux());

        chargerCreneaux();
    }

    private void chargerCreneaux() {
        findViewById(R.id.progress_reservation).setVisibility(View.VISIBLE);
        findViewById(R.id.liste_reservations_disponibles).setVisibility(View.GONE);
        findViewById(R.id.layout_reservation_vide).setVisibility(View.GONE);
        findViewById(R.id.layout_reservation_erreur).setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = disponibiliteDao.listerLibresAvecPrestataire();
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    if (curseur.getCount() == 0) {
                        findViewById(R.id.liste_reservations_disponibles).setVisibility(View.GONE);
                        findViewById(R.id.layout_reservation_vide).setVisibility(View.VISIBLE);
                    } else {
                        findViewById(R.id.liste_reservations_disponibles).setVisibility(View.VISIBLE);
                        findViewById(R.id.layout_reservation_vide).setVisibility(View.GONE);
                    }
                    findViewById(R.id.progress_reservation).setVisibility(View.GONE);
                    findViewById(R.id.layout_reservation_erreur).setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement creneaux", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_reservation).setVisibility(View.GONE);
                    findViewById(R.id.liste_reservations_disponibles).setVisibility(View.GONE);
                    findViewById(R.id.layout_reservation_vide).setVisibility(View.GONE);
                    findViewById(R.id.layout_reservation_erreur).setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void confirmerReservation(final long disponibiliteId) {
        Cursor curseur = disponibiliteDao.trouverParId(disponibiliteId);
        try {
            if (!curseur.moveToFirst()) {
                return;
            }
            long prestataireId = curseur.getLong(curseur.getColumnIndexOrThrow(KhadmaContract.COL_PRESTATAIRE_ID));
            String date = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_DATE));
            String hDebut = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
            String hFin = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));

            String nomPrestataire = null;
            Cursor curseurPrestataire = new PrestataireDao(dbHelper).trouverParId(prestataireId);
            try {
                if (curseurPrestataire.moveToFirst()) {
                    nomPrestataire = curseurPrestataire.getString(
                            curseurPrestataire.getColumnIndexOrThrow(KhadmaContract.COL_NOM));
                }
            } finally {
                curseurPrestataire.close();
            }
            String nomAffiche = nomPrestataire != null ? nomPrestataire : getString(R.string.valeur_inconnue);

            new AlertDialog.Builder(this)
                    .setTitle(R.string.title_reservation)
                    .setMessage(getString(R.string.khadma_item_reservation_format,
                            nomAffiche, date, hDebut, hFin))
                    .setPositiveButton(R.string.btn_reserver, (dialog, which) -> {
                        creerReservation(disponibiliteId, prestataireId, date, hDebut, hFin);
                    })
                    .setNegativeButton(R.string.btn_annuler, null)
                    .show();
        } finally {
            curseur.close();
        }
    }

    private void creerReservation(final long disponibiliteId, final long prestataireId,
                                  final String date, final String heureDebut, final String heureFin) {
        new Thread(() -> {
            try {
                long resultat = reservationDao.ajouter(
                        clientId,
                        prestataireId,
                        disponibiliteId,
                        date,
                        heureDebut,
                        heureFin,
                        "",
                        null,
                        KhadmaContract.STATUT_EN_ATTENTE
                );
                if (resultat != -1L) {
                    disponibiliteDao.modifierStatut(disponibiliteId, KhadmaContract.STATUT_RESERVE);
                    runOnUiThread(() -> {
                        Toast.makeText(this, R.string.khadma_msg_reservation_creee, Toast.LENGTH_SHORT).show();
                        chargerCreneaux();
                    });
                } else {
                        runOnUiThread(() -> Toast.makeText(this, R.string.khadma_error_champ_requis, Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec creation reservation", e);
                runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
            }
        }).start();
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
