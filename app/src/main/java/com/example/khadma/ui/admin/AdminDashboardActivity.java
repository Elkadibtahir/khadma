package com.example.khadma.ui.admin;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AdminDashboardActivity";

    private static final int FILTRE_AUJOURDHUI = 0;
    private static final int FILTRE_7_JOURS = 1;
    private static final int FILTRE_30_JOURS = 2;
    private static final int FILTRE_TOUT = 3;
    private static final int NB_MOIS_GRAPHIQUE = 6;

    private KhadmaDbHelper dbHelper;
    private UtilisateurDao utilisateurDao;
    private PrestataireDao prestataireDao;
    private ReservationDao reservationDao;
    private AvisDao avisDao;
    private MessageDao messageDao;

    private Spinner spinnerFiltreTemporel;
    private ProgressBar progressChargement;
    private LinearLayout containerKpi;
    private LinearLayout gridActionsRapides;
    private DonutChartView donutReservations;
    private DonutChartView donutPrestataires;
    private LinearLayout legendeReservations;
    private LinearLayout legendePrestataires;
    private BarChartView barReservationsMois;
    private BarChartView barNotes;
    private LinearLayout containerTopPrestataires;
    private LinearLayout containerJournalActivite;
    private TextView tvJournalVide;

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
        containerKpi = findViewById(R.id.container_kpi);
        gridActionsRapides = findViewById(R.id.grid_actions_rapides);
        donutReservations = findViewById(R.id.donut_reservations);
        donutPrestataires = findViewById(R.id.donut_prestataires);
        legendeReservations = findViewById(R.id.legende_reservations);
        legendePrestataires = findViewById(R.id.legende_prestataires);
        barReservationsMois = findViewById(R.id.bar_reservations_mois);
        barNotes = findViewById(R.id.bar_notes);
        containerTopPrestataires = findViewById(R.id.container_top_prestataires);
        containerJournalActivite = findViewById(R.id.container_journal_activite);
        tvJournalVide = findViewById(R.id.tv_admin_journal_vide);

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

        String texteVide = getString(R.string.admin_chart_aucune_donnee);
        String libelleTotal = getString(R.string.admin_chart_total);
        donutReservations.setCentreSousTitre(libelleTotal);
        donutPrestataires.setCentreSousTitre(libelleTotal);
        barReservationsMois.setCouleurBarres(getColor(R.color.khadma_primary));
        barReservationsMois.setTexteVide(texteVide);
        barNotes.setCouleurBarres(getColor(R.color.khadma_secondary));
        barNotes.setTexteVide(texteVide);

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
                if (position == filtreActuel) {
                    return;
                }
                filtreActuel = position;
                chargerDashboard();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        configurerActionsRapides();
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
        params.setMargins(0, 0, 0, dim(R.dimen.space_s));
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

                int totalUtilisateurs = compterTousUtilisateurs();
                int totalClients = utilisateurDao.compterParRole(SessionManager.ROLE_CLIENT);
                int totalPrestataires = prestataireDao.compter();
                int prestatairesSuspendus = prestataireDao.compterParStatut(
                        KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU);

                int prestatairesEnAttente = prestataireDao.compterParStatutAvecDate(
                        KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE, dateDebut, dateFin);
                int prestatairesApprouves = prestataireDao.compterParStatutAvecDate(
                        KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE, dateDebut, dateFin);
                int prestatairesSuspendusFiltre = prestataireDao.compterParStatutAvecDate(
                        KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU, dateDebut, dateFin);
                int prestatairesRefuses = prestataireDao.compterParStatutAvecDate(
                        KhadmaContract.PRESTATIAIRE_STATUT_REFUSE, dateDebut, dateFin);

                int reservationsTotales = reservationDao.compterTousAvecDate(dateDebut, dateFin);
                int reservationsEnAttente = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_EN_ATTENTE, dateDebut, dateFin);
                int reservationsConfirmees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_ACCEPTEE, dateDebut, dateFin);
                int reservationsRefusees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_REFUSEE, dateDebut, dateFin);
                int reservationsTerminees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_TERMINEE, dateDebut, dateFin);
                int reservationsAnnulees = reservationDao.compterParStatutAvecDate(
                        KhadmaContract.STATUT_ANNULEE, dateDebut, dateFin);

                double tauxConfirmation = reservationsTotales > 0
                        ? (double) reservationsConfirmees / reservationsTotales * 100
                        : 0;

                double noteMoyenneGlobale = avisDao.calculerNoteMoyenneGlobaleAvecDate(dateDebut, dateFin);
                int nombreAvis = avisDao.compterAvisAvecDate(dateDebut, dateFin);
                int nombreMessages = messageDao.compterTousAvecDate(dateDebut, dateFin);

                int[] notesDistribution = avisDao.repartitionNotesAvecDate(dateDebut, dateFin);

                Map<String, Integer> reservationsParMois = reservationDao.compterParMois(NB_MOIS_GRAPHIQUE);
                int nbMois = reservationsParMois.size();
                String[] moisLabels = new String[nbMois];
                float[] moisValeurs = new float[nbMois];
                SimpleDateFormat cleMois = new SimpleDateFormat("yyyy-MM", Locale.US);
                SimpleDateFormat libelleMois = new SimpleDateFormat("MMM", Locale.FRENCH);
                int index = 0;
                for (Map.Entry<String, Integer> entree : reservationsParMois.entrySet()) {
                    String libelle = "";
                    try {
                        Date dateMois = cleMois.parse(entree.getKey());
                        if (dateMois != null) {
                            libelle = libelleMois.format(dateMois);
                        }
                    } catch (ParseException e) {
                        Log.w(TAG, "Mois invalide: " + entree.getKey(), e);
                    }
                    if (!libelle.isEmpty()) {
                        libelle = Character.toUpperCase(libelle.charAt(0)) + libelle.substring(1);
                    }
                    moisLabels[index] = libelle;
                    moisValeurs[index] = entree.getValue();
                    index++;
                }

                final DashboardStats stats = new DashboardStats();
                stats.totalUtilisateurs = totalUtilisateurs;
                stats.totalClients = totalClients;
                stats.totalPrestataires = totalPrestataires;
                stats.prestatairesSuspendus = prestatairesSuspendus;
                stats.prestatairesEnAttente = prestatairesEnAttente;
                stats.prestatairesApprouves = prestatairesApprouves;
                stats.prestatairesSuspendusFiltre = prestatairesSuspendusFiltre;
                stats.prestatairesRefuses = prestatairesRefuses;
                stats.reservationsTotales = reservationsTotales;
                stats.reservationsEnAttente = reservationsEnAttente;
                stats.reservationsConfirmees = reservationsConfirmees;
                stats.reservationsRefusees = reservationsRefusees;
                stats.reservationsTerminees = reservationsTerminees;
                stats.reservationsAnnulees = reservationsAnnulees;
                stats.tauxConfirmation = tauxConfirmation;
                stats.noteMoyenneGlobale = noteMoyenneGlobale;
                stats.nombreAvis = nombreAvis;
                stats.nombreMessages = nombreMessages;
                stats.moisLabels = moisLabels;
                stats.moisValeurs = moisValeurs;
                stats.notesDistribution = notesDistribution;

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
        afficherKpiCards(stats);
        afficherGraphiques(stats);
        afficherTopPrestataires();
        afficherJournalActivite();
    }

    private void afficherKpiCards(DashboardStats stats) {
        containerKpi.removeAllViews();

        List<String[]> cartes = new ArrayList<>();
        cartes.add(carteKpi(R.string.admin_kpi_utilisateurs_totaux, String.valueOf(stats.totalUtilisateurs)));
        cartes.add(carteKpi(R.string.admin_kpi_clients, String.valueOf(stats.totalClients)));
        cartes.add(carteKpi(R.string.admin_kpi_prestataires, String.valueOf(stats.totalPrestataires)));
        cartes.add(carteKpi(R.string.admin_kpi_actifs,
                String.valueOf(stats.totalPrestataires - stats.prestatairesSuspendus)));
        cartes.add(carteKpi(R.string.admin_kpi_suspendus, String.valueOf(stats.prestatairesSuspendus)));
        cartes.add(carteKpi(R.string.admin_kpi_reservations_totales, String.valueOf(stats.reservationsTotales)));
        cartes.add(carteKpi(R.string.admin_kpi_reservations_en_attente, String.valueOf(stats.reservationsEnAttente)));
        cartes.add(carteKpi(R.string.admin_kpi_reservations_confirmees, String.valueOf(stats.reservationsConfirmees)));
        cartes.add(carteKpi(R.string.admin_kpi_reservations_refusees, String.valueOf(stats.reservationsRefusees)));
        cartes.add(carteKpi(R.string.admin_kpi_reservations_terminees, String.valueOf(stats.reservationsTerminees)));
        cartes.add(carteKpi(R.string.admin_kpi_reservations_annulees, String.valueOf(stats.reservationsAnnulees)));
        cartes.add(carteKpi(R.string.admin_kpi_taux_confirmation,
                String.format(Locale.getDefault(), "%.0f%%", stats.tauxConfirmation)));
        cartes.add(carteKpi(R.string.admin_kpi_note_moyenne_globale,
                String.format(Locale.getDefault(), "%.1f / 5", stats.noteMoyenneGlobale)));
        cartes.add(carteKpi(R.string.admin_kpi_nombre_avis, String.valueOf(stats.nombreAvis)));
        cartes.add(carteKpi(R.string.admin_kpi_nombre_messages, String.valueOf(stats.nombreMessages)));

        int marge = dim(R.dimen.space_xs);
        int margeBas = dim(R.dimen.space_s);
        for (int i = 0; i < cartes.size(); i += 2) {
            LinearLayout ligne = new LinearLayout(this);
            ligne.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lpLigne = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lpLigne.bottomMargin = margeBas;
            ligne.setLayoutParams(lpLigne);

            LinearLayout.LayoutParams lpGauche = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lpGauche.setMargins(0, 0, marge, 0);
            ligne.addView(creerCarteKpi(cartes.get(i)), lpGauche);

            if (i + 1 < cartes.size()) {
                LinearLayout.LayoutParams lpDroite = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                lpDroite.setMargins(marge, 0, 0, 0);
                ligne.addView(creerCarteKpi(cartes.get(i + 1)), lpDroite);
            } else {
                View espace = new View(this);
                LinearLayout.LayoutParams lpEspace = new LinearLayout.LayoutParams(0, 1, 1f);
                lpEspace.setMargins(marge, 0, 0, 0);
                ligne.addView(espace, lpEspace);
            }
            containerKpi.addView(ligne);
        }
    }

    private String[] carteKpi(int libelleId, String valeur) {
        return new String[]{getString(libelleId), valeur};
    }

    private View creerCarteKpi(String[] contenu) {
        LinearLayout carte = new LinearLayout(this);
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setBackgroundResource(R.drawable.bg_carte);
        int pad = dim(R.dimen.space_m);
        carte.setPadding(pad, pad, pad, pad);
        carte.setMinimumHeight((int) (84 * getResources().getDisplayMetrics().density));

        TextView tvValeur = new TextView(this);
        tvValeur.setText(contenu[1]);
        tvValeur.setTextColor(getColor(R.color.khadma_primary));
        tvValeur.setTextSize(22f);
        tvValeur.setTypeface(null, Typeface.BOLD);
        carte.addView(tvValeur);

        TextView tvLibelle = new TextView(this);
        tvLibelle.setText(contenu[0]);
        tvLibelle.setTextColor(getColor(R.color.khadma_text_secondary));
        tvLibelle.setTextSize(13f);
        LinearLayout.LayoutParams lpLibelle = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpLibelle.topMargin = dim(R.dimen.space_xs);
        carte.addView(tvLibelle, lpLibelle);
        return carte;
    }

    private void afficherGraphiques(DashboardStats stats) {
        int[] valeursReservations = {
                stats.reservationsEnAttente,
                stats.reservationsConfirmees,
                stats.reservationsRefusees,
                stats.reservationsTerminees,
                stats.reservationsAnnulees
        };
        int[] couleursReservations = resoudreCouleurs(
                R.color.khadma_chart_attente,
                R.color.khadma_chart_acceptee,
                R.color.khadma_chart_refusee,
                R.color.khadma_chart_terminee,
                R.color.khadma_chart_annulee);
        String[] libellesReservations = {
                getString(R.string.statut_en_attente_display),
                getString(R.string.statut_confirmee_display),
                getString(R.string.statut_refusee_display),
                getString(R.string.statut_terminee_display),
                getString(R.string.statut_annulee_display)
        };
        donutReservations.setDonnees(versFloats(valeursReservations), couleursReservations);
        donutReservations.setCentreTexte(String.valueOf(stats.reservationsTotales));
        afficherLegende(legendeReservations, libellesReservations, valeursReservations, couleursReservations);

        int[] valeursPrestataires = {
                stats.prestatairesApprouves,
                stats.prestatairesEnAttente,
                stats.prestatairesSuspendusFiltre,
                stats.prestatairesRefuses
        };
        int[] couleursPrestataires = resoudreCouleurs(
                R.color.khadma_chart_acceptee,
                R.color.khadma_chart_attente,
                R.color.khadma_chart_annulee,
                R.color.khadma_chart_refusee);
        String[] libellesPrestataires = {
                getString(R.string.admin_statut_libelle_approuve),
                getString(R.string.admin_statut_libelle_en_attente),
                getString(R.string.admin_statut_libelle_suspendu),
                getString(R.string.admin_statut_libelle_refuse)
        };
        int totalPrestatairesFiltre = 0;
        for (int valeur : valeursPrestataires) {
            totalPrestatairesFiltre += valeur;
        }
        donutPrestataires.setDonnees(versFloats(valeursPrestataires), couleursPrestataires);
        donutPrestataires.setCentreTexte(String.valueOf(totalPrestatairesFiltre));
        afficherLegende(legendePrestataires, libellesPrestataires, valeursPrestataires, couleursPrestataires);

        barReservationsMois.setDonnees(stats.moisLabels, stats.moisValeurs);

        String[] libellesNotes = new String[5];
        float[] valeursNotes = new float[5];
        for (int i = 0; i < 5; i++) {
            libellesNotes[i] = (i + 1) + "\u2605";
            valeursNotes[i] = stats.notesDistribution[i];
        }
        barNotes.setDonnees(libellesNotes, valeursNotes);
    }

    private float[] versFloats(int[] valeurs) {
        float[] resultat = new float[valeurs.length];
        for (int i = 0; i < valeurs.length; i++) {
            resultat[i] = valeurs[i];
        }
        return resultat;
    }

    private int[] resoudreCouleurs(int... couleurIds) {
        int[] resolues = new int[couleurIds.length];
        for (int i = 0; i < couleurIds.length; i++) {
            resolues[i] = getColor(couleurIds[i]);
        }
        return resolues;
    }

    private void afficherLegende(LinearLayout conteneur, String[] libelles, int[] valeurs, int[] couleurs) {
        conteneur.removeAllViews();
        int total = 0;
        for (int valeur : valeurs) {
            total += valeur;
        }
        int taillePoint = (int) (10 * getResources().getDisplayMetrics().density);
        int margeTexte = dim(R.dimen.space_s);
        int margeLigne = dim(R.dimen.space_xs);

        for (int i = 0; i < libelles.length; i++) {
            LinearLayout ligne = new LinearLayout(this);
            ligne.setOrientation(LinearLayout.HORIZONTAL);
            ligne.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lpLigne = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lpLigne.bottomMargin = margeLigne;
            ligne.setLayoutParams(lpLigne);

            View point = new View(this);
            GradientDrawable fond = new GradientDrawable();
            fond.setShape(GradientDrawable.OVAL);
            fond.setColor(couleurs[i]);
            point.setBackground(fond);
            ligne.addView(point, new LinearLayout.LayoutParams(taillePoint, taillePoint));

            TextView tv = new TextView(this);
            String texte;
            if (total > 0) {
                double pourcentage = valeurs[i] * 100.0 / total;
                texte = String.format(Locale.getDefault(), "%s : %d (%.0f%%)",
                        libelles[i], valeurs[i], pourcentage);
            } else {
                texte = String.format(Locale.getDefault(), "%s : 0 (0%%)", libelles[i]);
            }
            tv.setText(texte);
            tv.setTextColor(getColor(R.color.khadma_on_surface));
            tv.setTextSize(13f);
            LinearLayout.LayoutParams lpTexte = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lpTexte.leftMargin = margeTexte;
            ligne.addView(tv, lpTexte);

            conteneur.addView(ligne);
        }
    }

    private void afficherTopPrestataires() {
        containerTopPrestataires.removeAllViews();
        Cursor cursor = prestataireDao.listerApprouves();
        try {
            int idxNom = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOM);
            int idxMetier = cursor.getColumnIndexOrThrow(KhadmaContract.COL_METIER);
            int idxNote = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOTE_MOYENNE);

            while (cursor.moveToNext()) {
                String nom = lireTexte(cursor, idxNom);
                if (nom == null) {
                    nom = "";
                }
                String metier = lireTexte(cursor, idxMetier);
                double note = cursor.getDouble(idxNote);

                LinearLayout carte = new LinearLayout(this);
                carte.setOrientation(LinearLayout.HORIZONTAL);
                carte.setGravity(Gravity.CENTER_VERTICAL);
                carte.setBackgroundResource(R.drawable.bg_carte);
                int padH = dim(R.dimen.space_m);
                int padV = dim(R.dimen.space_s);
                carte.setPadding(padH, padV, padH, padV);
                LinearLayout.LayoutParams lpCarte = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lpCarte.bottomMargin = dim(R.dimen.space_s);
                carte.setLayoutParams(lpCarte);

                LinearLayout colonne = new LinearLayout(this);
                colonne.setOrientation(LinearLayout.VERTICAL);

                TextView tvNom = new TextView(this);
                tvNom.setText(nom);
                tvNom.setTextColor(getColor(R.color.khadma_on_surface));
                tvNom.setTextSize(15f);
                tvNom.setTypeface(null, Typeface.BOLD);
                colonne.addView(tvNom);

                if (metier != null && !metier.isEmpty()) {
                    TextView tvMetier = new TextView(this);
                    tvMetier.setText(metier);
                    tvMetier.setTextColor(getColor(R.color.khadma_text_secondary));
                    tvMetier.setTextSize(13f);
                    colonne.addView(tvMetier);
                }
                carte.addView(colonne, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvNote = new TextView(this);
                tvNote.setText(String.format(Locale.getDefault(), "%.1f / 5 \u2605", note));
                tvNote.setTextColor(getColor(R.color.khadma_secondary));
                tvNote.setTextSize(14f);
                tvNote.setTypeface(null, Typeface.BOLD);
                carte.addView(tvNote);

                containerTopPrestataires.addView(carte);
            }
        } finally {
            cursor.close();
        }

        if (containerTopPrestataires.getChildCount() == 0) {
            TextView tvVide = new TextView(this);
            tvVide.setText(R.string.admin_aucun_prestataire);
            tvVide.setTextColor(getColor(R.color.khadma_text_secondary));
            tvVide.setTextSize(14f);
            int pad = dim(R.dimen.space_m);
            tvVide.setPadding(pad, pad, pad, pad);
            tvVide.setGravity(Gravity.CENTER);
            containerTopPrestataires.addView(tvVide);
        }
    }

    private void afficherJournalActivite() {
        List<String> journal = new ArrayList<>();

        Cursor cursorRes = reservationDao.listerParDateAvecLimite(5);
        try {
            int idxNom = cursorRes.getColumnIndexOrThrow("nom_prestataire");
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

        Cursor cursorAvis = avisDao.listerAvecLimite(5);
        try {
            int idxClient = cursorAvis.getColumnIndexOrThrow("nom_client");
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

        containerJournalActivite.removeAllViews();
        if (journal.isEmpty()) {
            containerJournalActivite.setVisibility(View.GONE);
            tvJournalVide.setVisibility(View.VISIBLE);
            return;
        }
        containerJournalActivite.setVisibility(View.VISIBLE);
        tvJournalVide.setVisibility(View.GONE);

        int padH = dim(R.dimen.space_m);
        int padV = dim(R.dimen.space_s);
        int marge = dim(R.dimen.space_xs);
        for (String entree : journal) {
            TextView tv = new TextView(this);
            tv.setText("• " + entree);
            tv.setTextColor(getColor(R.color.khadma_on_surface));
            tv.setTextSize(14f);
            tv.setBackgroundResource(R.drawable.bg_carte);
            tv.setPadding(padH, padV, padH, padV);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = marge;
            containerJournalActivite.addView(tv, lp);
        }
    }

    private String lireTexte(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    private int dim(int resId) {
        return getResources().getDimensionPixelSize(resId);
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
    protected void onDestroy() {
        handlerPrincipal.removeCallbacksAndMessages(null);
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    private static class DashboardStats {
        int totalUtilisateurs;
        int totalClients;
        int totalPrestataires;
        int prestatairesSuspendus;
        int prestatairesEnAttente;
        int prestatairesApprouves;
        int prestatairesSuspendusFiltre;
        int prestatairesRefuses;
        int reservationsTotales;
        int reservationsEnAttente;
        int reservationsConfirmees;
        int reservationsRefusees;
        int reservationsTerminees;
        int reservationsAnnulees;
        double tauxConfirmation;
        double noteMoyenneGlobale;
        int nombreAvis;
        int nombreMessages;
        String[] moisLabels;
        float[] moisValeurs;
        int[] notesDistribution;
    }
}
