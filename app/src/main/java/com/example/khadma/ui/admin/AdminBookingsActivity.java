package com.example.khadma.ui.admin;

import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.util.SessionManager;

public class AdminBookingsActivity extends AppCompatActivity {

    private static final String TAG = "AdminBookingsActivity";

    private KhadmaDbHelper dbHelper;
    private ReservationDao reservationDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private ListView liste;
    private View layoutVide;
    private View layoutErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_bookings);

        dbHelper = new KhadmaDbHelper(this);
        reservationDao = new ReservationDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        liste = findViewById(R.id.liste_admin_bookings);
        layoutVide = findViewById(R.id.layout_admin_bookings_vide);
        layoutErreur = findViewById(R.id.layout_admin_bookings_erreur);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.admin_action_gestion_reservations);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_booking, null,
                new String[]{
                        KhadmaContract.COL_NOM + " AS nom_prestataire",
                        KhadmaContract.COL_DATE_RESERVATION,
                        KhadmaContract.COL_HEURE_DEBUT,
                        KhadmaContract.COL_HEURE_FIN,
                        KhadmaContract.COL_STATUT
                },
                new int[]{
                        R.id.tv_admin_booking_prestataire,
                        R.id.tv_admin_booking_date,
                        R.id.tv_admin_booking_statut
                }, 0);
        adapter.setViewBinder((view, cursor, columnIndex) -> {
            if (view.getId() == R.id.tv_admin_booking_prestataire) {
                String nom = cursor.getString(cursor.getColumnIndexOrThrow("nom_prestataire"));
                String metier = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_METIER));
                ((TextView) view).setText(nom + " — " + metier);
                return true;
            }
            if (view.getId() == R.id.tv_admin_booking_date) {
                String date = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_DATE_RESERVATION));
                String hDebut = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
                String hFin = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));
                ((TextView) view).setText(date + " " + hDebut + "-" + hFin);
                return true;
            }
            if (view.getId() == R.id.tv_admin_booking_statut) {
                String statut = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_STATUT));
                ((TextView) view).setText(statut);
                return true;
            }
            return false;
        });

        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            changerStatutReservation(id);
            return true;
        });

        chargerReservations();
    }

    private void chargerReservations() {
        findViewById(R.id.progress_admin_bookings).setVisibility(View.VISIBLE);
        liste.setVisibility(View.GONE);
        layoutVide.setVisibility(View.GONE);
        layoutErreur.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = reservationDao.lister();
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    if (curseur.getCount() == 0) {
                        liste.setVisibility(View.GONE);
                        layoutVide.setVisibility(View.VISIBLE);
                    } else {
                        liste.setVisibility(View.VISIBLE);
                        layoutVide.setVisibility(View.GONE);
                    }
                    findViewById(R.id.progress_admin_bookings).setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement reservations", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_admin_bookings).setVisibility(View.GONE);
                    liste.setVisibility(View.GONE);
                    layoutVide.setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void changerStatutReservation(long reservationId) {
        Cursor curseur = reservationDao.trouverParId(reservationId);
        try {
            if (!curseur.moveToFirst()) {
                return;
            }
            String statutActuel = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_STATUT));

            android.widget.ArrayAdapter<String> adaptateur = new android.widget.ArrayAdapter<>(this,
                    android.R.layout.select_dialog_singlechoice);
            adaptateur.add(KhadmaContract.STATUT_EN_ATTENTE);
            adaptateur.add(KhadmaContract.STATUT_ACCEPTEE);
            adaptateur.add(KhadmaContract.STATUT_REFUSEE);
            adaptateur.add(KhadmaContract.STATUT_TERMINEE);
            adaptateur.add(KhadmaContract.STATUT_ANNULEE);

            new AlertDialog.Builder(this)
                    .setTitle(R.string.admin_action_modifier)
                    .setAdapter(adaptateur, (dialog, which) -> {
                        String nouveauStatut = adaptateur.getItem(which);
                        if (!nouveauStatut.equals(statutActuel)) {
                            new Thread(() -> {
                                try {
                                    reservationDao.modifierStatut(reservationId, nouveauStatut);
                                    runOnUiThread(() -> chargerReservations());
                                } catch (Exception e) {
                                    Log.e(TAG, "Echec changement statut reservation", e);
                                }
                            }).start();
                        }
                    })
                    .setNegativeButton(R.string.btn_annuler, null)
                    .show();
        } finally {
            curseur.close();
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