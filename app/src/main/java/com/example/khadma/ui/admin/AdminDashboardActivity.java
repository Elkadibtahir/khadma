package com.example.khadma.ui.admin;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.AvisDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.MessageDao;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AdminDashboardActivity";

    private static final int FILTRE_AUJOURDHUI = 0;
    private static final int FILTRE_7_JOURS = 1;
    private static final int FILTRE_30_JOURS = 2;
    private static final int FILTRE_TOUT = 3;

    private KhadmaDbHelper dbHelper;
    private UtilisateurDao utilisateurDao;
    private PrestataireDao prestataireDao;
    private ReservationDao reservationDao;
    private AvisDao avisDao;
    private MessageDao messageDao;

    private Spinner spinnerFiltreTemporel;
    private ProgressBar progressChargement;
    private TableLayout tableKpi;
    private LinearLayout gridActionsRapides;
    private ListView listeTopPrestataires;
    private ListView listeJournalActivite;
    private TextView tvJournalVide;

    // Barres de progression réservations
    private ProgressBar progresReservationsEnAttente;
    private ProgressBar progresReservationsConfirmees;
    private TextView txtReservationsEnAttente;
    private TextView txtReservationsConfirmees;

    // Barres de progression prestataires
    private ProgressBar progresPrestatairesEnAttente;
    private TextView txtPrestatairesEnAttente;

    private int filtreActuel = FILTRE_TOUT;
    private final Handler handlerPrincipal = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_dashboard);

        dbHelper = new KhadmaDbHelper(this);
        utilisateurDao = new UtilisateurDao(dbHelper);
        prestataireDao = new PrestataireDao(dbHelper);
        reservationDao = new ReservationDao(dbHelper);
        avisDao = new AvisDao(dbHelper);
        messageDao = new MessageDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        spinnerFiltreTemporel = findViewById(R.id.spinner_admin_filtre_temporel);
        progressChargement = findViewById(R.id.progress_admin_dashboard);
        tableKpi = findViewById(R.id.table_kpi);
        gridActionsRapides = findViewById(R.id.grid_actions_rapides);
        listeTopPrestataires = findViewById(R.id.liste_top_prestataires);
        listeJournalActivite = findViewById(R.id.liste_journal_activite);
        tvJournalVide = findViewById(R.id.tv_admin_journal_vide);

        progresReservationsEnAttente = findViewById(R.id.progres_reservations_en_attente);
        progresReservationsConfirmees = findViewById(R.id.progres_reservations_confirmees);
        txtReservationsEnAttente = findViewById(R.id.txt_reservations_en_attente);
        txtReservationsConfirmees = findViewById(R.id.txt_reservations_confirmees);

        progresPrestatairesEnAttente = findViewById(R.id.progres_prestataires_en_attente);
        txtPrestatairesEnAttente = findViewById(R.id.txt_prestataires_en_attente);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_admin_dashboard);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        String nom = getIntent().getStringExtra(IntentKeys.EXTRA_UTILISATEUR_NOM);
        if (nom == null) {
            nom = SessionManager.getNom(this);
        }
        TextView tvBienvenue = findViewById(R.id.tv_admin_bienvenue);
        tvBienvenue.setText(getString(R.string.admin_bienvenue, nom));

        // Spinner filtre temporel
        String[] filtres = {
                getString(R.string.admin_filtre_aujourdhui),
                getString(R.string.admin_filtre_7_jours),
                getString(R.string.admin_filtre_30_jours),
                getString(R.string.admin_filtre_tout)
        };
        ArrayAdapter<String> adaptateurFiltre = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, filtres);
        adaptateurFiltre.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFiltreTemporel.setAdapter(adaptateurFiltre);
        spinnerFiltreTemporel.setSelection(FILTRE_TOUT);
        spinnerFiltreTemporel.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filtreActuel = position;
                chargerDashboard();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Actions rapides
        configurerActionsRapides();

        chargerDashboard();
    }

    private void configurerActionsRapides() {
        gridActionsRapides.removeAllViews();

        ajouterBoutonActionRapide(R.string.admin_action_gestion_prestataires,
                com.example.khadma.ui.admin.AdminProvidersActivity.class);
        ajouterBoutonActionRapide(R.string.admin_action_gestion_utilisateurs,
                com.example.khadma.ui.admin.AdminUsersActivity.class);
        ajouterBoutonActionRapide(R.string.admin_action_gestion_reservations,
                com.example.khadma.ui.admin.AdminBookingsActivity.class);
        ajouterBoutonActionRapide(R.string.admin_action_moderation,
                com.example.khadma.ui.admin.AdminModerationActivity.class);
        ajouterBoutonActionRapide(R.string.admin_action_categories,
                com.example.khadma.ui.admin.AdminCategoryActivity.class);
    }

    private void ajouterBoutonActionRapide(int libelleId, Class<?> destination) {
        Button btn = new Button(this);
        btn.setText(getString(libelleId));
        btn.setTextColor(getColor(R.color.khadma_on_surface));
        btn.setTextSize(14f);
        btn.setAllCaps(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, getResources().getDimensionPixelSize(R.dimen.space_s));
        btn.setLayoutParams(params);
        btn.setBackgroundResource(android.R.drawable.btn_default);
        btn.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, destination);
            intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ID,
                    SessionManager.getId(AdminDashboardActivity.this));
            intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ROLE,
                    SessionManager.getRole(AdminDashboardActivity.this));
            startActivity(intent);
        });
        gridActionsRapides.addView(btn);
    }

    private void chargerDashboard() {
        progressChargement.setVisibility(View.VISIBLE);

        new Thread(() -> {
            try {
                String[] dates = calculerPlageDates(filtreActuel);
                String dateDebut = dates[0];
                String dateFin = dates[1];

                // KPI Utilisateurs
                int totalUtilisateurs = compterTousUtilisateurs();
                int totalClients = utilisateurDao.compterParRole(SessionManager.ROLE_CLIENT);
                int totalPrestataires = prestataireDao.compter();
                int prestatairesSuspendus = prestataireDao.compterParStatut(
                        KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU);

                // KPI Prestataires par statut (filtré par date de création)
                int prestatairesEnAttente = prestataireDao.compterParStatutAvecDate(
                        KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE, dateDebut, dateFin);
                int prestatairesApprouves = prestataireDao.compterParStatutAvecDate(
                        KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE, dateDebut, dateFin);

                // KPI Réservations (filtré par date_reservation)
                int reservationsTotales = reservationDao.compterTousAvecDate(dateDebut, dateFin);
                int reservationsEnAttente = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_EN_ATTENTE, dateDebut, dateFin);
                int reservationsConfirmees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_ACCEPTEE, dateDebut, dateFin);
                int reservationsTerminees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_TERMINEE, dateDebut, dateFin);
                int reservationsAnnulees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_ANNULEE, dateDebut, dateFin);

                double tauxConfirmation = reservationsTotales > 0
                        ? (double) reservationsConfirmees / reservationsTotales * 100
                        : 0;

                // KPI Qualité
                double noteMoyenneGlobale = avisDao.calculerNoteMoyenneGlobaleAvecDate(dateDebut, dateFin);
                int nombreAvis = avisDao.compterAvisAvecDate(dateDebut, dateFin);
                int nombreMessages = messageDao.compterTousAvecDate(dateDebut, dateFin);

                final DashboardStats stats = new DashboardStats(
                        totalUtilisateurs, totalClients, totalPrestataires, prestatairesSuspendus,
                        prestatairesEnAttente, prestatairesApprouves,
                        reservationsTotales, reservationsEnAttente, reservationsConfirmees,
                        reservationsTerminees, reservationsAnnulees, tauxConfirmation,
                        noteMoyenneGlobale, nombreAvis, nombreMessages
                );

                handlerPrincipal.post(() -> afficherDashboard(stats));
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement dashboard", e);
                handlerPrincipal.post(() -> {
                    progressChargement.setVisibility(View.GONE);
                    Toast.makeText(AdminDashboardActivity.this,
                            R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private String[] calculerPlageDates(int filtre) {
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String dateFin = sdf.format(cal.getTime());
        String dateDebut;

        switch (filtre) {
            case FILTRE_AUJOURDHUI:
                dateDebut = dateFin;
                break;
            case FILTRE_7_JOURS:
                cal.add(Calendar.DAY_OF_MONTH, -6);
                dateDebut = sdf.format(cal.getTime());
                break;
            case FILTRE_30_JOURS:
                cal.add(Calendar.DAY_OF_MONTH, -29);
                dateDebut = sdf.format(cal.getTime());
                break;
            case FILTRE_TOUT:
            default:
                dateDebut = "1970-01-01";
                break;
        }
        return new String[]{dateDebut, dateFin};
    }

    private int compterTousUtilisateurs() {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS, null);
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    private void afficherDashboard(DashboardStats stats) {
        progressChargement.setVisibility(View.GONE);

        // Nettoyer et remplir TableLayout KPI
        tableKpi.removeAllViews();

        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_utilisateurs_totaux), String.valueOf(stats.totalUtilisateurs));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_clients), String.valueOf(stats.totalClients));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_prestataires), String.valueOf(stats.totalPrestataires));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_actifs),
                String.valueOf(stats.totalPrestataires - stats.prestatairesSuspendus));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_suspendus), String.valueOf(stats.prestatairesSuspendus));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_reservations_totales), String.valueOf(stats.reservationsTotales));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_reservations_en_attente), String.valueOf(stats.reservationsEnAttente));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_reservations_confirmees), String.valueOf(stats.reservationsConfirmees));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_reservations_terminees), String.valueOf(stats.reservationsTerminees));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_reservations_annulees), String.valueOf(stats.reservationsAnnulees));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_taux_confirmation),
                String.format(Locale.getDefault(), "%.0f%%", stats.tauxConfirmation));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_note_moyenne_globale),
                String.format(Locale.getDefault(), "%.1f / 5", stats.noteMoyenneGlobale));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_nombre_avis), String.valueOf(stats.nombreAvis));
        ajouterLigneKpi(tableKpi,
                getString(R.string.admin_kpi_nombre_messages), String.valueOf(stats.nombreMessages));

        // Barres de progression réservations
        if (stats.reservationsTotales > 0) {
            int pctEnAttente = (int) ((double) stats.reservationsEnAttente / stats.reservationsTotales * 100);
            int pctConfirmees = (int) ((double) stats.reservationsConfirmees / stats.reservationsTotales * 100);
            progresReservationsEnAttente.setProgress(pctEnAttente);
            progresReservationsConfirmees.setProgress(pctConfirmees);
            txtReservationsEnAttente.setText(pctEnAttente + "%");
            txtReservationsConfirmees.setText(pctConfirmees + "%");
        } else {
            progresReservationsEnAttente.setProgress(0);
            progresReservationsConfirmees.setProgress(0);
            txtReservationsEnAttente.setText("0%");
            txtReservationsConfirmees.setText("0%");
        }

        // Barre de progression prestataires en attente
        if (stats.totalPrestataires > 0) {
            int pct = (int) ((double) stats.prestatairesEnAttente / stats.totalPrestataires * 100);
            progresPrestatairesEnAttente.setProgress(pct);
            txtPrestatairesEnAttente.setText(pct + "%");
        } else {
            progresPrestatairesEnAttente.setProgress(0);
            txtPrestatairesEnAttente.setText("0%");
        }

        // Top prestataires (mieux notés)
        afficherTopPrestataires();

        // Journal d'activité récent (simulé depuis les données récentes)
        afficherJournalActivite();
    }

    private void ajouterLigneKpi(TableLayout table, String libelle, String valeur) {
        TableRow row = new TableRow(this);
        row.setLayoutParams(new TableLayout.LayoutParams(
                TableLayout.LayoutParams.MATCH_PARENT,
                TableLayout.LayoutParams.WRAP_CONTENT));
        row.setPadding(0, getResources().getDimensionPixelSize(R.dimen.space_xs), 0, 0);

        TextView tvLibelle = new TextView(this);
        tvLibelle.setText(libelle);
        tvLibelle.setTextColor(getColor(R.color.khadma_text_secondary));
        tvLibelle.setTextSize(14f);

        TextView tvValeur = new TextView(this);
        tvValeur.setText(valeur);
        tvValeur.setTextColor(getColor(R.color.khadma_on_surface));
        tvValeur.setTextSize(18f);
        tvValeur.setTypeface(null, android.graphics.Typeface.BOLD);
        tvValeur.setGravity(android.view.Gravity.END);

        row.addView(tvLibelle);
        row.addView(tvValeur);
        table.addView(row);
    }

    private void afficherTopPrestataires() {
        // Récupérer les prestataires approuvés triés par note moyenne
        Cursor cursor = prestataireDao.listerApprouves();
        List<String> items = new ArrayList<>();
        try {
            int idxNom = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOM);
            int idxMetier = cursor.getColumnIndexOrThrow(KhadmaContract.COL_METIER);
            int idxNote = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOTE_MOYENNE);

            while (cursor.moveToNext()) {
                String nom = lireTexte(cursor, idxNom);
                String metier = lireTexte(cursor, idxMetier);
                double note = cursor.getDouble(idxNote);
                items.add(nom + " — " + metier + " (" + String.format(Locale.getDefault(), "%.1f", note) + "/5)");
            }
        } finally {
            cursor.close();
        }

        ArrayAdapter<String> adaptateur = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, items);
        listeTopPrestataires.setAdapter(adaptateur);
    }

    private void afficherJournalActivite() {
        // Journal simulé à partir des actions récentes (dernières réservations, avis)
        List<String> journal = new ArrayList<>();

        // Dernières réservations
        Cursor cursorRes = reservationDao.listerParDateAvecLimite(5);
        try {
            int idxNom = cursorRes.getColumnIndexOrThrow(KhadmaContract.COL_NOM + " AS nom_prestataire");
            int idxDate = cursorRes.getColumnIndexOrThrow(KhadmaContract.COL_DATE_RESERVATION);
            int idxStatut = cursorRes.getColumnIndexOrThrow(KhadmaContract.COL_STATUT);
            while (cursorRes.moveToNext()) {
                String nom = lireTexte(cursorRes, idxNom);
                String date = lireTexte(cursorRes, idxDate);
                String statut = lireTexte(cursorRes, idxStatut);
                journal.add("Réservation pour " + nom + " — " + statut + " (" + date + ")");
            }
        } finally {
            cursorRes.close();
        }

        // Derniers avis
        Cursor cursorAvis = avisDao.listerAvecLimite(5);
        try {
            int idxClient = cursorAvis.getColumnIndexOrThrow(KhadmaContract.COL_NOM + " AS nom_client");
            int idxNote = cursorAvis.getColumnIndexOrThrow(KhadmaContract.COL_NOTE);
            int idxDate = cursorAvis.getColumnIndexOrThrow(KhadmaContract.COL_DATE_AVIS);
            while (cursorAvis.moveToNext()) {
                String client = lireTexte(cursorAvis, idxClient);
                int note = cursorAvis.getInt(idxNote);
                String date = lireTexte(cursorAvis, idxDate);
                journal.add("Avis de " + client + " — " + note + "/5 (" + date + ")");
            }
        } finally {
            cursorAvis.close();
        }

        if (journal.isEmpty()) {
            listeJournalActivite.setVisibility(View.GONE);
            tvJournalVide.setVisibility(View.VISIBLE);
        } else {
            listeJournalActivite.setVisibility(View.VISIBLE);
            tvJournalVide.setVisibility(View.GONE);
            ArrayAdapter<String> adaptateur = new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, journal);
            listeJournalActivite.setAdapter(adaptateur);
        }
    }

    private String lireTexte(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        getMenuInflater().inflate(R.menu.menu_admin, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_admin_actualiser) {
            chargerDashboard();
            Toast.makeText(this, R.string.admin_actualiser_donnees, Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_admin_filtrer_periode) {
            spinnerFiltreTemporel.performClick();
            return true;
        } else if (id == R.id.action_admin_deconnexion) {
            seDeconnecter();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void seDeconnecter() {
        SessionManager.fermerSession(this);
        Intent intent = new Intent(this, com.example.khadma.ui.LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        chargerDashboard();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
        chargerDashboard();
    }

    @Override
    protected void onDestroy() {
        handlerPrincipal.removeCallbacksAndMessages(null);
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    // ==================== Inner class DashboardStats ====================
    private static class DashboardStats {
        int totalUtilisateurs;
        int totalClients;
        int totalPrestataires;
        int prestatairesSuspendus;
        int prestatairesEnAttente;
        int prestatairesApprouves;
        int reservationsTotales;
        int reservationsEnAttente;
        int reservationsConfirmees;
        int reservationsTerminees;
        int reservationsAnnulees;
        double tauxConfirmation;
        double noteMoyenneGlobale;
        int nombreAvis;
        int nombreMessages;

        DashboardStats(int totalUtilisateurs, int totalClients, int totalPrestataires,
                       int prestatairesSuspendus, int prestatairesEnAttente, int prestatairesApprouves,
                       int reservationsTotales, int reservationsEnAttente, int reservationsConfirmees,
                       int reservationsTerminees, int reservationsAnnulees, double tauxConfirmation,
                       double noteMoyenneGlobale, int nombreAvis, int nombreMessages) {
            this.totalUtilisateurs = totalUtilisateurs;
            this.totalClients = totalClients;
            this.totalPrestataires = totalPrestataires;
            this.prestatairesSuspendus = prestatairesSuspendus;
            this.prestatairesEnAttente = prestatairesEnAttente;
            this.prestatairesApprouves = prestatairesApprouves;
            this.reservationsTotales = reservationsTotales;
            this.reservationsEnAttente = reservationsEnAttente;
            this.reservationsConfirmees = reservationsConfirmees;
            this.reservationsTerminees = reservationsTerminees;
            this.reservationsAnnulees = reservationsAnnulees;
            this.tauxConfirmation = tauxConfirmation;
            this.noteMoyenneGlobale = noteMoyenneGlobale;
            this.nombreAvis = nombreAvis;
            this.nombreMessages = nombreMessages;
        }
    }
}
