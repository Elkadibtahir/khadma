package com.example.khadma.ui;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.DisponibiliteDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.util.Formats;
import com.example.khadma.util.IntentKeys;

public class ReservationActivity extends BaseActivity {

    private long prestataireId;
    private SimpleCursorAdapter adapter;
    private ListView liste;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation);
        if (!exigerRole(KhadmaContract.ROLE_CLIENT)) {
            return;
        }
        configurerBarre(R.string.title_reservation, true);
        prestataireId = getIntent().getLongExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, -1L);

        adapter = new SimpleCursorAdapter(this, R.layout.item_reservation, null,
                new String[]{"nom_prestataire", KhadmaContract.COL_DATE, "ville_prestataire"},
                new int[]{R.id.tv_item_reservation_prestataire, R.id.tv_item_reservation_datetime,
                        R.id.tv_item_reservation_ville}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (view.getId() == R.id.tv_item_reservation_prestataire) {
                String metier = c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_METIER));
                String nom = c.getString(column);
                ((TextView) view).setText(metier.isEmpty() ? nom : nom + " — " + metier);
                return true;
            }
            if (view.getId() == R.id.tv_item_reservation_datetime) {
                ((TextView) view).setText(decrire(c));
                return true;
            }
            return false;
        });

        liste = findViewById(R.id.liste_reservations_disponibles);
        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, view, position, id) ->
                confirmerReservation(id, decrire((Cursor) adapter.getItem(position))));
        findViewById(R.id.btn_reservation_reessayer).setOnClickListener(v -> actualiserListe());
    }

    private String decrire(Cursor c) {
        return getString(R.string.creneau_format,
                Formats.date(c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_DATE))),
                c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT)),
                c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            actualiserListe();
        }
    }

    private void actualiserListe() {
        View erreur = findViewById(R.id.layout_reservation_erreur);
        erreur.setVisibility(View.GONE);
        executer(findViewById(R.id.progress_reservation),
                () -> new DisponibiliteDao(dbHelper).getBookableSlots(prestataireId),
                curseur -> {
                    adapter.changeCursor(curseur);
                    afficherListe(liste, findViewById(R.id.layout_reservation_vide), curseur.getCount());
                },
                e -> erreur.setVisibility(View.VISIBLE));
    }

    private void confirmerReservation(long creneauId, String description) {
        EditText etAdresse = new EditText(this);
        etAdresse.setHint(R.string.label_adresse);
        EditText etNote = new EditText(this);
        etNote.setHint(R.string.hint_note_client);
        LinearLayout champs = new LinearLayout(this);
        champs.setOrientation(LinearLayout.VERTICAL);
        int marge = getResources().getDimensionPixelSize(R.dimen.space_l);
        champs.setPadding(marge, 0, marge, 0);
        champs.addView(etAdresse);
        champs.addView(etNote);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(description)
                .setView(champs)
                .setPositiveButton(R.string.btn_reserver, null)
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String adresse = etAdresse.getText().toString().trim();
            if (adresse.isEmpty()) {
                etAdresse.setError(getString(R.string.khadma_error_champ_requis));
                return;
            }
            String note = etNote.getText().toString().trim();
            dialog.dismiss();
            executer(findViewById(R.id.progress_reservation),
                    () -> new ReservationDao(dbHelper)
                            .createBooking(utilisateur.getId(), creneauId, adresse, note),
                    id -> {
                        toast(id == -1L ? R.string.khadma_error_creneau_indisponible
                                : R.string.khadma_msg_reservation_creee);
                        actualiserListe();
                    });
        });
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) {
            adapter.changeCursor(null);
        }
        super.onDestroy();
    }
}
