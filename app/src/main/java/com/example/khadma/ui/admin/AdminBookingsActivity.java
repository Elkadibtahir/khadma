package com.example.khadma.ui.admin;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.modele.Reservation;
import com.example.khadma.util.Formats;

import java.util.ArrayList;
import java.util.List;

public class AdminBookingsActivity extends AdminListeActivity {

    private static final String[] STATUTS = {
            KhadmaContract.STATUT_ACCEPTEE, KhadmaContract.STATUT_REFUSEE,
            KhadmaContract.STATUT_TERMINEE, KhadmaContract.STATUT_ANNULEE
    };

    private ReservationDao reservationDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!initialiser(savedInstanceState, R.layout.activity_admin_bookings,
                R.string.admin_action_gestion_reservations, R.id.liste_admin_bookings,
                R.id.layout_admin_bookings_vide, R.id.layout_admin_bookings_erreur,
                R.id.progress_admin_bookings, R.id.btn_admin_bookings_reessayer)) {
            return;
        }
        reservationDao = new ReservationDao(dbHelper);
        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_booking, null,
                new String[]{"nom_prestataire", KhadmaContract.COL_DATE_RESERVATION,
                        KhadmaContract.COL_STATUT},
                new int[]{R.id.tv_admin_booking_prestataire, R.id.tv_admin_booking_date,
                        R.id.tv_admin_booking_statut}, 0);
        adapter.setViewBinder((view, c, column) -> {
            TextView texte = (TextView) view;
            if (view.getId() == R.id.tv_admin_booking_prestataire) {
                texte.setText(champ(c, "nom_client") + " → " + champ(c, "nom_prestataire"));
            } else if (view.getId() == R.id.tv_admin_booking_date) {
                texte.setText(getString(R.string.creneau_format, Formats.date(c.getString(column)),
                        champ(c, KhadmaContract.COL_HEURE_DEBUT), champ(c, KhadmaContract.COL_HEURE_FIN)));
            } else {
                texte.setText(Formats.statutReservation(this, c.getString(column)));
            }
            return true;
        });
        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, view, position, id) -> ouvrirActions(id));
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirActions(id);
            return true;
        });
    }

    @Override
    protected Cursor requete() {
        return reservationDao.getAllBookings();
    }

    private void ouvrirActions(long id) {
        Reservation r = reservationDao.getBookingById(id);
        if (r == null) {
            return;
        }
        List<String> statuts = new ArrayList<>();
        List<String> libelles = new ArrayList<>();
        for (String statut : STATUTS) {
            if (ReservationDao.transitionPermise(r.statut, statut)) {
                statuts.add(statut);
                libelles.add(Formats.statutReservation(this, statut));
            }
        }
        libelles.add(getString(R.string.admin_action_supprimer));
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_action_modifier)
                .setItems(libelles.toArray(new String[0]), (d, choix) -> {
                    if (choix == statuts.size()) {
                        confirmerSuppression(id);
                        return;
                    }
                    String statut = statuts.get(choix);
                    modifier(() -> {
                        if (reservationDao.updateBookingStatus(id, statut) != 1) {
                            return false;
                        }
                        journaliser("STATUT " + statut, "RESERVATION", id, r.nomClient);
                        return true;
                    }, R.string.reservation_mise_a_jour, R.string.khadma_error_transition_reservation);
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void confirmerSuppression(long id) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(R.string.admin_dialog_confirmer_suppression_message)
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) -> modifier(() -> {
                    if (reservationDao.deleteBooking(id) != 1) {
                        return false;
                    }
                    journaliser("SUPPRESSION", "RESERVATION", id, null);
                    return true;
                }, R.string.admin_msg_element_supprime, R.string.error_operation))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }
}
