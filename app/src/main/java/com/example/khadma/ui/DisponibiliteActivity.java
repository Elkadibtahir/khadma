package com.example.khadma.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.DisponibiliteDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.util.SessionManager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DisponibiliteActivity extends AppCompatActivity {

    private static final String TAG = "DisponibiliteActivity";
    private static final SimpleDateFormat FORMAT_AFFICHAGE_DATE = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private static final SimpleDateFormat FORMAT_STORAGE_DATE = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private static final SimpleDateFormat FORMAT_DATE_HEURE = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    private long prestataireId;
    private KhadmaDbHelper dbHelper;
    private DisponibiliteDao disponibiliteDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private Button btnAjouter;
    private TextView tvDateSelectionnee;
    private TextView tvHeureDebut;
    private TextView tvHeureFin;

    private Calendar calendarSelectionne = Calendar.getInstance();
    private int heureDebut = 9;
    private int minuteDebut = 0;
    private int heureFin = 11;
    private int minuteFin = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_disponibilite);

        dbHelper = new KhadmaDbHelper(this);

        prestataireId = getIntent().getLongExtra("extra_prestataire_id", -1L);
        if (prestataireId == -1L) {
            String idStr = SessionManager.getId(this);
            if (idStr == null || idStr.isEmpty()) {
                Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            Cursor curseurPrestataire = new PrestataireDao(dbHelper)
                    .trouverParUtilisateurId(Long.parseLong(idStr));
            try {
                if (curseurPrestataire.moveToFirst()) {
                    prestataireId = curseurPrestataire.getLong(
                            curseurPrestataire.getColumnIndexOrThrow("_id"));
                }
            } finally {
                curseurPrestataire.close();
            }
        }
        if (prestataireId == -1L) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        disponibiliteDao = new DisponibiliteDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        btnAjouter = findViewById(R.id.btn_disponibilite_ajouter);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_disponibilite);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        String[] from = {
                KhadmaContract.COL_DATE,
                KhadmaContract.COL_HEURE_DEBUT,
                KhadmaContract.COL_HEURE_FIN,
                KhadmaContract.COL_STATUT
        };
        int[] to = {
                R.id.tv_item_disponibilite_datetime,
                R.id.tv_item_disponibilite_statut,
                R.id.tv_item_disponibilite_statut,
                R.id.tv_item_disponibilite_statut
        };

        adapter = new SimpleCursorAdapter(
                this,
                R.layout.item_disponibilite,
                null,
                from,
                to,
                0
        );
        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                if (view.getId() == R.id.tv_item_disponibilite_datetime) {
                    String date = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_DATE));
                    String heureDebutStr = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
                    String heureFinStr = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));
                    String texte = formaterDateAffichage(date) + " de " + heureDebutStr + " à " + heureFinStr;
                    ((TextView) view).setText(texte);
                    return true;
                }
                if (view.getId() == R.id.tv_item_disponibilite_statut) {
                    String statut = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_STATUT));
                    String libelle = libelleStatutDisponibilite(statut);
                    ((TextView) view).setText(getString(R.string.label_statut) + " : " + libelle);
                    return true;
                }
                return false;
            }
        });

        ListView liste = findViewById(R.id.liste_disponibilites);
        liste.setAdapter(adapter);

        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmerSuppression(id);
            return true;
        });

        btnAjouter.setOnClickListener(v -> afficherDialogDisponibilite(-1L));

        findViewById(R.id.btn_disponibilite_reessayer).setOnClickListener(v -> chargerDisponibilites());

        chargerDisponibilites();
    }

    private void chargerDisponibilites() {
        afficherChargement(true);
        new Thread(() -> {
            try {
                Cursor curseur = disponibiliteDao.listerParPrestataire(prestataireId);
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    afficherVide(curseur.getCount() == 0);
                    afficherChargement(false);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement disponibilites", e);
                runOnUiThread(() -> {
                    afficherChargement(false);
                    afficherErreur(true);
                });
            }
        }).start();
    }

    private void afficherDialogDisponibilite(final long idExistante) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_disponibilite, null);
        builder.setView(dialogView);

        tvDateSelectionnee = dialogView.findViewById(R.id.tv_dialog_date);
        tvHeureDebut = dialogView.findViewById(R.id.tv_dialog_heure_debut);
        tvHeureFin = dialogView.findViewById(R.id.tv_dialog_heure_fin);

        if (idExistante != -1L) {
            chargerDonneesDisponibilite(idExistante);
        }

        tvDateSelectionnee.setOnClickListener(v -> afficherDatePicker(idExistante));
        tvHeureDebut.setOnClickListener(v -> afficherHeurePicker(true, idExistante));
        tvHeureFin.setOnClickListener(v -> afficherHeurePicker(false, idExistante));

        builder.setTitle(idExistante == -1L ? getString(R.string.btn_disponibilite_ajouter) : getString(R.string.title_disponibilite));
        builder.setPositiveButton(R.string.btn_register_creer, (dialog, which) -> enregistrerDisponibilite(idExistante));
        builder.setNegativeButton(R.string.btn_annuler, null);
        builder.show();
    }

    private void chargerDonneesDisponibilite(long id) {
        Cursor curseur = disponibiliteDao.trouverParId(id);
        try {
            if (curseur.moveToFirst()) {
                String date = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_DATE));
                String heureDebutStr = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
                String heureFinStr = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));

                tvDateSelectionnee.setText(formaterDateAffichage(date));
                calendarSelectionne.setTime(parserDate(date));

                String[] partiesDebut = heureDebutStr.split(":");
                heureDebut = Integer.parseInt(partiesDebut[0]);
                minuteDebut = Integer.parseInt(partiesDebut[1]);
                tvHeureDebut.setText(heureDebutStr);

                String[] partiesFin = heureFinStr.split(":");
                heureFin = Integer.parseInt(partiesFin[0]);
                minuteFin = Integer.parseInt(partiesFin[1]);
                tvHeureFin.setText(heureFinStr);
            }
        } finally {
            curseur.close();
        }
    }

    private void afficherDatePicker(final long idExistante) {
        new DatePickerDialog(this, (view, annee, mois, jour) -> {
            calendarSelectionne.set(annee, mois, jour);
            tvDateSelectionnee.setText(FORMAT_AFFICHAGE_DATE.format(calendarSelectionne.getTime()));
        }, calendarSelectionne.get(Calendar.YEAR), calendarSelectionne.get(Calendar.MONTH), calendarSelectionne.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void afficherHeurePicker(final boolean estDebut, final long idExistante) {
        new TimePickerDialog(this, (view, heure, minute) -> {
            if (estDebut) {
                heureDebut = heure;
                minuteDebut = minute;
                tvHeureDebut.setText(String.format(Locale.getDefault(), "%02d:%02d", heure, minute));
            } else {
                heureFin = heure;
                minuteFin = minute;
                tvHeureFin.setText(String.format(Locale.getDefault(), "%02d:%02d", heure, minute));
            }
        }, estDebut ? heureDebut : heureFin, estDebut ? minuteDebut : minuteFin, true).show();
    }

    private void enregistrerDisponibilite(final long idExistante) {
        String dateStockage = FORMAT_STORAGE_DATE.format(calendarSelectionne.getTime());
        String heureDebutStr = String.format(Locale.getDefault(), "%02d:%02d", heureDebut, minuteDebut);
        String heureFinStr = String.format(Locale.getDefault(), "%02d:%02d", heureFin, minuteFin);

        if (TextUtils.isEmpty(dateStockage) || TextUtils.isEmpty(heureDebutStr) || TextUtils.isEmpty(heureFinStr)) {
            Toast.makeText(this, R.string.khadma_error_champ_requis, Toast.LENGTH_SHORT).show();
            return;
        }

        Date debut = parserDateHeure(dateStockage + " " + heureDebutStr);
        Date fin = parserDateHeure(dateStockage + " " + heureFinStr);
        if (debut == null || fin == null || !fin.after(debut)) {
            Toast.makeText(this, R.string.khadma_error_champ_requis, Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar aujourdhui = Calendar.getInstance();
        aujourdhui.set(Calendar.HOUR_OF_DAY, 0);
        aujourdhui.set(Calendar.MINUTE, 0);
        aujourdhui.set(Calendar.SECOND, 0);
        aujourdhui.set(Calendar.MILLISECOND, 0);
        if (calendarSelectionne.before(aujourdhui)) {
            Toast.makeText(this, R.string.khadma_error_date_passe, Toast.LENGTH_SHORT).show();
            return;
        }

        if (conflitExiste(idExistante, dateStockage, debut, fin)) {
            Toast.makeText(this, R.string.khadma_error_conflit_creneau, Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                if (idExistante == -1L) {
                    long resultat = disponibiliteDao.ajouter(prestataireId, dateStockage, heureDebutStr, heureFinStr);
                    if (resultat != -1L) {
                        runOnUiThread(() -> {
                            Toast.makeText(this, R.string.khadma_msg_disponibilite_ajoutee, Toast.LENGTH_SHORT).show();
                            chargerDisponibilites();
                        });
                    } else {
                        runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
                    }
                } else {
                    int lignes = disponibiliteDao.modifier(idExistante, dateStockage, heureDebutStr, heureFinStr, KhadmaContract.STATUT_LIBRE);
                    if (lignes > 0) {
                        runOnUiThread(() -> {
                            Toast.makeText(this, R.string.khadma_msg_disponibilite_modifiee, Toast.LENGTH_SHORT).show();
                            chargerDisponibilites();
                        });
                    } else {
                        runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec enregistrement disponibilite", e);
                runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private boolean conflitExiste(long idExclure, String dateStockage, Date debut, Date fin) {
        Cursor curseur = disponibiliteDao.listerParPrestataireEtDate(prestataireId, dateStockage);
        try {
            while (curseur.moveToNext()) {
                long id = curseur.getLong(curseur.getColumnIndexOrThrow("_id"));
                if (id == idExclure) {
                    continue;
                }
                String hDebut = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_DEBUT));
                String hFin = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_HEURE_FIN));
                Date existDebut = parserDateHeure(dateStockage + " " + hDebut);
                Date existFin = parserDateHeure(dateStockage + " " + hFin);
                if (existDebut != null && existFin != null && debut.before(existFin) && fin.after(existDebut)) {
                    return true;
                }
            }
        } finally {
            curseur.close();
        }
        return false;
    }

    private void confirmerSuppression(final long id) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.khadma_dialog_suppression_titre)
                .setMessage(R.string.khadma_dialog_suppression_message)
                .setPositiveButton(R.string.btn_deconnecter, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            int lignes = disponibiliteDao.supprimer(id);
                            if (lignes > 0) {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, R.string.khadma_msg_disponibilite_supprimee, Toast.LENGTH_SHORT).show();
                                    chargerDisponibilites();
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec suppression disponibilite", e);
                        }
                    }).start();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private String formaterDateAffichage(String dateStockage) {
        try {
            return FORMAT_AFFICHAGE_DATE.format(FORMAT_STORAGE_DATE.parse(dateStockage));
        } catch (ParseException e) {
            return dateStockage;
        }
    }

    private Date parserDate(String dateStockage) {
        try {
            return FORMAT_STORAGE_DATE.parse(dateStockage);
        } catch (ParseException e) {
            return null;
        }
    }

    private Date parserDateHeure(String dateTimeStockage) {
        try {
            return FORMAT_DATE_HEURE.parse(dateTimeStockage);
        } catch (ParseException e) {
            return null;
        }
    }

    private String libelleStatutDisponibilite(String statut) {
        switch (statut) {
            case KhadmaContract.STATUT_LIBRE:
                return getString(R.string.statut_libre_display);
            case KhadmaContract.STATUT_RESERVE:
                return getString(R.string.statut_reserve_display);
            default:
                return statut;
        }
    }

    private void afficherChargement(boolean enCours) {
        findViewById(R.id.progress_disponibilite).setVisibility(enCours ? View.VISIBLE : View.GONE);
        if (enCours) {
            findViewById(R.id.liste_disponibilites).setVisibility(View.GONE);
            findViewById(R.id.layout_disponibilite_vide).setVisibility(View.GONE);
            findViewById(R.id.layout_disponibilite_erreur).setVisibility(View.GONE);
        }
    }

    private void afficherVide(boolean vide) {
        findViewById(R.id.liste_disponibilites).setVisibility(vide ? View.GONE : View.VISIBLE);
        findViewById(R.id.layout_disponibilite_vide).setVisibility(vide ? View.VISIBLE : View.GONE);
        findViewById(R.id.layout_disponibilite_erreur).setVisibility(View.GONE);
    }

    private void afficherErreur(boolean erreur) {
        findViewById(R.id.liste_disponibilites).setVisibility(View.GONE);
        findViewById(R.id.layout_disponibilite_vide).setVisibility(View.GONE);
        findViewById(R.id.layout_disponibilite_erreur).setVisibility(erreur ? View.VISIBLE : View.GONE);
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
