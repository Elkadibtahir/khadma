package com.example.khadma.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.util.Formats;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.IntentUtils;

import java.util.Calendar;

/** Réservations du client, ou réservations reçues quand l'utilisateur est prestataire. */
public class MesReservationsActivity extends BaseActivity {

    private boolean prestataire;
    private long prestataireId;
    private ReservationDao reservationDao;
    private SimpleCursorAdapter adapter;
    private ListView liste;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mes_reservations);
        if (!exigerRole(KhadmaContract.ROLE_CLIENT, KhadmaContract.ROLE_PRESTATAIRE)) {
            return;
        }
        prestataire = KhadmaContract.ROLE_PRESTATAIRE.equals(utilisateur.getRole());
        configurerBarre(prestataire ? R.string.title_reservations_recues
                : R.string.title_mes_reservations, true);
        reservationDao = new ReservationDao(dbHelper);
        if (prestataire) {
            Prestataire p = new PrestataireDao(dbHelper).getProviderByUserId(utilisateur.getId());
            prestataireId = p.getId();
        }

        adapter = new SimpleCursorAdapter(this, R.layout.item_mes_reservations, null,
                new String[]{KhadmaContract.COL_STATUT},
                new int[]{R.id.tv_item_mes_reservations_statut}, 0) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View vue = super.getView(position, convertView, parent);
                lier(vue, (Cursor) getItem(position));
                return vue;
            }
        };
        adapter.setViewBinder((view, c, column) -> true);

        liste = findViewById(R.id.liste_mes_reservations);
        liste.setAdapter(adapter);
        findViewById(R.id.btn_mes_reservations_reessayer).setOnClickListener(v -> actualiserListe());
    }

    private static String champ(Cursor c, String colonne) {
        return c.getString(c.getColumnIndexOrThrow(colonne));
    }

    private void lier(View vue, Cursor c) {
        long id = c.getLong(c.getColumnIndexOrThrow("_id"));
        String statut = champ(c, KhadmaContract.COL_STATUT);
        String date = champ(c, KhadmaContract.COL_DATE_RESERVATION);
        String heure = champ(c, KhadmaContract.COL_HEURE_DEBUT);
        String autreNom = champ(c, prestataire ? "nom_client" : "nom_prestataire");
        String telephone = champ(c, prestataire ? "telephone_client" : "telephone_prestataire");
        String metier = champ(c, KhadmaContract.COL_METIER);

        texte(vue, R.id.tv_item_mes_reservations_prestataire,
                prestataire || metier.isEmpty() ? autreNom : autreNom + " — " + metier);
        texte(vue, R.id.tv_item_mes_reservations_statut, Formats.statutReservation(this, statut));
        texte(vue, R.id.tv_item_mes_reservations_datetime,
                getString(R.string.creneau_format, Formats.date(date), heure,
                        champ(c, KhadmaContract.COL_HEURE_FIN))
                        + " — " + champ(c, KhadmaContract.COL_ADRESSE));

        bouton(vue, R.id.btn_item_mes_reservations_message, true, R.string.btn_ouvrir_messagerie,
                v -> startActivity(new Intent(this, MessagerieActivity.class)
                        .putExtra(IntentKeys.EXTRA_RESERVATION_ID, id)));
        bouton(vue, R.id.btn_item_mes_reservations_appeler, true, R.string.btn_appeler_prestataire,
                v -> IntentUtils.appeler(this, telephone));
        boolean enAttente = KhadmaContract.STATUT_EN_ATTENTE.equals(statut);
        boolean acceptee = KhadmaContract.STATUT_ACCEPTEE.equals(statut);
        long prestataireLigne = c.getLong(c.getColumnIndexOrThrow(KhadmaContract.COL_PRESTATAIRE_ID));

        bouton(vue, R.id.btn_item_mes_reservations_avis,
                !prestataire && KhadmaContract.STATUT_TERMINEE.equals(statut), R.string.btn_ouvrir_avis,
                v -> startActivity(new Intent(this, AvisActivity.class)
                        .putExtra(IntentKeys.EXTRA_RESERVATION_ID, id)
                        .putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, prestataireLigne)));
        bouton(vue, R.id.btn_item_mes_reservations_accepter, prestataire && (enAttente || acceptee),
                enAttente ? R.string.btn_accepter : R.string.btn_terminer,
                v -> changerStatut(id, enAttente
                        ? KhadmaContract.STATUT_ACCEPTEE : KhadmaContract.STATUT_TERMINEE));
        bouton(vue, R.id.btn_item_mes_reservations_reporter, !prestataire && (enAttente || acceptee),
                R.string.btn_reporter, v -> reporter(id, date, heure));
        boolean refus = prestataire && enAttente;
        bouton(vue, R.id.btn_item_mes_reservations_annuler, enAttente || acceptee,
                refus ? R.string.admin_action_refuser : R.string.btn_annuler_reservation,
                v -> confirmer(id, refus
                        ? KhadmaContract.STATUT_REFUSEE : KhadmaContract.STATUT_ANNULEE));
    }

    private static void texte(View vue, int id, String valeur) {
        ((TextView) vue.findViewById(id)).setText(valeur);
    }

    private static void bouton(View vue, int id, boolean visible, int libelle,
                               View.OnClickListener action) {
        Button bouton = vue.findViewById(id);
        bouton.setVisibility(visible ? View.VISIBLE : View.GONE);
        bouton.setText(libelle);
        bouton.setOnClickListener(action);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            actualiserListe();
        }
    }

    private void actualiserListe() {
        View erreur = findViewById(R.id.layout_mes_reservations_erreur);
        erreur.setVisibility(View.GONE);
        executer(findViewById(R.id.progress_mes_reservations),
                () -> prestataire ? reservationDao.getBookingsByProvider(prestataireId)
                        : reservationDao.getBookingsByClient(utilisateur.getId()),
                curseur -> {
                    adapter.changeCursor(curseur);
                    afficherListe(liste, findViewById(R.id.layout_mes_reservations_vide), curseur.getCount());
                },
                e -> erreur.setVisibility(View.VISIBLE));
    }

    private void confirmer(long id, String statut) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.khadma_dialog_annulation_titre)
                .setMessage(R.string.khadma_dialog_annulation_message)
                .setPositiveButton(android.R.string.ok, (d, w) -> changerStatut(id, statut))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void changerStatut(long id, String statut) {
        executer(findViewById(R.id.progress_mes_reservations),
                () -> reservationDao.updateBookingStatus(id, statut),
                lignes -> {
                    toast(lignes > 0 ? R.string.reservation_mise_a_jour
                            : R.string.khadma_error_transition_reservation);
                    actualiserListe();
                });
    }

    private void reporter(long id, String date, String heure) {
        String[] d = date.split("-");
        String[] h = heure.split(":");
        DatePickerDialog calendrier = new DatePickerDialog(this, (v1, annee, mois, jour) -> {
            Calendar choisi = Calendar.getInstance();
            choisi.set(annee, mois, jour);
            new TimePickerDialog(this, (v2, hh, mm) -> executer(
                    findViewById(R.id.progress_mes_reservations),
                    () -> reservationDao.updateBookingSchedule(id,
                            Formats.dateStockage(choisi), Formats.heure(hh, mm)),
                    ok -> {
                        toast(ok ? R.string.reservation_reportee : R.string.error_report_impossible);
                        actualiserListe();
                    }), Integer.parseInt(h[0]), Integer.parseInt(h[1]), true).show();
        }, Integer.parseInt(d[0]), Integer.parseInt(d[1]) - 1, Integer.parseInt(d[2]));
        calendrier.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        calendrier.show();
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) {
            adapter.changeCursor(null);
        }
        super.onDestroy();
    }
}
