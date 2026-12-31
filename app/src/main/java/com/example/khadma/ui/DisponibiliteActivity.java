package com.example.khadma.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.DisponibiliteDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.util.Formats;
import com.example.khadma.util.Validation;

import java.util.Calendar;

public class DisponibiliteActivity extends BaseActivity {

    private long prestataireId;
    private DisponibiliteDao disponibiliteDao;
    private SimpleCursorAdapter adapter;
    private ListView liste;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_disponibilite);
        if (!exigerRole(KhadmaContract.ROLE_PRESTATAIRE)) {
            return;
        }
        configurerBarre(R.string.title_disponibilite, true);
        disponibiliteDao = new DisponibiliteDao(dbHelper);
        // Toujours le profil de la session : on ne gère jamais les créneaux d'un autre.
        Prestataire p = new PrestataireDao(dbHelper).getProviderByUserId(utilisateur.getId());
        prestataireId = p.getId();

        adapter = new SimpleCursorAdapter(this, R.layout.item_disponibilite, null,
                new String[]{KhadmaContract.COL_DATE, KhadmaContract.COL_STATUT},
                new int[]{R.id.tv_item_disponibilite_datetime, R.id.tv_item_disponibilite_statut}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (view.getId() == R.id.tv_item_disponibilite_datetime) {
                ((TextView) view).setText(getString(R.string.creneau_format,
                        Formats.date(c.getString(2)), c.getString(3), c.getString(4)));
            } else {
                ((TextView) view).setText(getString(R.string.khadma_item_reservation_statut_format,
                        getString(KhadmaContract.STATUT_LIBRE.equals(c.getString(5))
                                ? R.string.statut_libre_display : R.string.statut_reserve_display)));
            }
            return true;
        });

        liste = findViewById(R.id.liste_disponibilites);
        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, view, position, id) -> modifier(id));
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmerSuppression(id);
            return true;
        });
        findViewById(R.id.btn_disponibilite_ajouter).setOnClickListener(v -> afficherDialog(-1L, null, "09:00", "11:00"));
        findViewById(R.id.btn_disponibilite_reessayer).setOnClickListener(v -> actualiserListe());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            actualiserListe();
        }
    }

    private void actualiserListe() {
        View erreur = findViewById(R.id.layout_disponibilite_erreur);
        erreur.setVisibility(View.GONE);
        executer(findViewById(R.id.progress_disponibilite),
                () -> disponibiliteDao.getAvailabilitiesByProvider(prestataireId),
                curseur -> {
                    adapter.changeCursor(curseur);
                    afficherListe(liste, findViewById(R.id.layout_disponibilite_vide), curseur.getCount());
                },
                e -> erreur.setVisibility(View.VISIBLE));
    }

    private void modifier(long id) {
        Cursor c = disponibiliteDao.getAvailabilityById(id);
        try {
            if (!c.moveToFirst()) {
                return;
            }
            if (!KhadmaContract.STATUT_LIBRE.equals(c.getString(5))) {
                toast(R.string.error_creneau_reserve);
                return;
            }
            afficherDialog(id, c.getString(2), c.getString(3), c.getString(4));
        } finally {
            c.close();
        }
    }

    private void afficherDialog(long id, String date, String debut, String fin) {
        View vue = getLayoutInflater().inflate(R.layout.dialog_disponibilite, null);
        TextView tvDate = vue.findViewById(R.id.tv_dialog_date);
        TextView tvDebut = vue.findViewById(R.id.tv_dialog_heure_debut);
        TextView tvFin = vue.findViewById(R.id.tv_dialog_heure_fin);

        Calendar demain = Calendar.getInstance();
        demain.add(Calendar.DAY_OF_MONTH, 1);
        choisirDate(tvDate, date != null ? date : Formats.dateStockage(demain));
        tvDebut.setText(debut);
        tvFin.setText(fin);
        tvDate.setOnClickListener(v -> ouvrirCalendrier(tvDate));
        tvDebut.setOnClickListener(v -> ouvrirHorloge(tvDebut));
        tvFin.setOnClickListener(v -> ouvrirHorloge(tvFin));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(id == -1L ? R.string.btn_disponibilite_ajouter : R.string.admin_action_modifier)
                .setView(vue)
                .setPositiveButton(R.string.btn_enregistrer, null)
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
        // Le dialogue reste ouvert tant que la saisie est refusée.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String jour = (String) tvDate.getTag();
            String h1 = tvDebut.getText().toString();
            String h2 = tvFin.getText().toString();
            if (!Validation.creneauValide(jour, h1, h2)) {
                toast(R.string.error_creneau_invalide);
                return;
            }
            executer(findViewById(R.id.progress_disponibilite),
                    () -> id == -1L
                            ? disponibiliteDao.addAvailability(prestataireId, jour, h1, h2) != -1L
                            : disponibiliteDao.updateAvailability(id, jour, h1, h2) > 0,
                    ok -> {
                        if (ok) {
                            dialog.dismiss();
                            toast(id == -1L ? R.string.khadma_msg_disponibilite_ajoutee
                                    : R.string.khadma_msg_disponibilite_modifiee);
                            actualiserListe();
                        } else {
                            toast(R.string.khadma_error_conflit_creneau);
                        }
                    });
        });
    }

    /** La date de stockage est conservée dans le tag, l'affichage en jj/mm/aaaa dans le texte. */
    private static void choisirDate(TextView champ, String stockage) {
        champ.setTag(stockage);
        champ.setText(Formats.date(stockage));
    }

    private void ouvrirCalendrier(TextView champ) {
        String[] p = ((String) champ.getTag()).split("-");
        DatePickerDialog dialog = new DatePickerDialog(this, (view, annee, mois, jour) -> {
            Calendar choisi = Calendar.getInstance();
            choisi.set(annee, mois, jour);
            choisirDate(champ, Formats.dateStockage(choisi));
        }, Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void ouvrirHorloge(TextView champ) {
        String[] p = champ.getText().toString().split(":");
        new TimePickerDialog(this, (view, heure, minute) -> champ.setText(Formats.heure(heure, minute)),
                Integer.parseInt(p[0]), Integer.parseInt(p[1]), true).show();
    }

    private void confirmerSuppression(long id) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.khadma_dialog_suppression_titre)
                .setMessage(R.string.khadma_dialog_suppression_message)
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) ->
                        executer(findViewById(R.id.progress_disponibilite),
                                () -> disponibiliteDao.deleteAvailability(id),
                                lignes -> {
                                    toast(lignes > 0 ? R.string.khadma_msg_disponibilite_supprimee
                                            : R.string.error_creneau_reserve);
                                    actualiserListe();
                                }))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) {
            adapter.changeCursor(null);
        }
        super.onDestroy();
    }
}
