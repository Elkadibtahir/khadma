package com.example.khadma.ui.admin;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.database.Cursor;
import android.os.Bundle;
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


import com.example.khadma.R;
import com.example.khadma.data.AdminLogDao;
import com.example.khadma.data.CategorieDao;
import com.example.khadma.data.AvisDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.MessageDao;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.ui.BaseActivity;
import com.example.khadma.ui.ProfilActivity;
import com.google.android.material.button.MaterialButton;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminDashboardActivity extends BaseActivity {

    private static final String TAG = "AdminDashboardActivity";
    private static final String STATE_FILTRE = "state_filtre";
    private static final long JOUR_MS = 24L * 60 * 60 * 1000;

    private static final int FILTRE_AUJOURDHUI = 0;
    private static final int FILTRE_7_JOURS = 1;
    private static final int FILTRE_30_JOURS = 2;
    private static final int FILTRE_TOUT = 3;
    private static final int NB_MOIS_GRAPHIQUE = 6;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_dashboard);
        if (!exigerRole(KhadmaContract.ROLE_ADMIN)) {
            return;
        }
        configurerBarre(R.string.title_admin_dashboard, false);
        if (savedInstanceState != null) {
            filtreActuel = savedInstanceState.getInt(STATE_FILTRE, FILTRE_TOUT);
        }
        utilisateurDao = new UtilisateurDao(dbHelper);
        prestataireDao = new PrestataireDao(dbHelper);
        reservationDao = new ReservationDao(dbHelper);
        avisDao = new AvisDao(dbHelper);
        messageDao = new MessageDao(dbHelper);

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

        TextView tvBienvenue = findViewById(R.id.tv_admin_bienvenue);
        tvBienvenue.setText(getString(R.string.admin_bienvenue, utilisateur.getNom()));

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
        spinnerFiltreTemporel.setSelection(filtreActuel);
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
        ajouterBoutonActionRapide(R.string.title_profil, ProfilActivity.class);
    }

    private void ajouterBoutonActionRapide(int libelleId, Class<?> destination) {
        Button btn = new MaterialButton(this);
        btn.setText(getString(libelleId));
        btn.setAllCaps(false);
        btn.setOnClickListener(v -> startActivity(new Intent(this, destination)));
        gridActionsRapides.addView(btn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private void chargerDashboard() {
        final long[] periode = calculerPeriode(filtreActuel);
        final int filtre = filtreActuel;
        executer(progressChargement, () -> lireStatistiques(periode[0], periode[1]), stats -> {
            if (filtre == filtreActuel) {
                afficherDashboard(stats);
            }
        });
    }

    /** Bornes en millisecondes : depuis minuit (aujourd'hui), 6 ou 29 jours avant, ou tout. */
    private static long[] calculerPeriode(int filtre) {
        Calendar minuit = Calendar.getInstance();
        minuit.set(Calendar.HOUR_OF_DAY, 0);
        minuit.set(Calendar.MINUTE, 0);
        minuit.set(Calendar.SECOND, 0);
        minuit.set(Calendar.MILLISECOND, 0);
        long fin = System.currentTimeMillis() + JOUR_MS;
        switch (filtre) {
            case FILTRE_AUJOURDHUI:
                return new long[]{minuit.getTimeInMillis(), fin};
            case FILTRE_7_JOURS:
                minuit.add(Calendar.DAY_OF_MONTH, -6);
                return new long[]{minuit.getTimeInMillis(), fin};
            case FILTRE_30_JOURS:
                minuit.add(Calendar.DAY_OF_MONTH, -29);
                return new long[]{minuit.getTimeInMillis(), fin};
            default:
                return new long[]{0L, fin};
        }
    }

    /** Toutes les lectures du tableau de bord, exécutées sur un thread secondaire. */
    private DashboardStats lireStatistiques(long debut, long fin) {
        DashboardStats stats = new DashboardStats();
        stats.totalUtilisateurs = utilisateurDao.countUsers();
        stats.totalClients = utilisateurDao.countUsersByRole(KhadmaContract.ROLE_CLIENT);
        stats.nouveauxUtilisateurs = utilisateurDao.countUsersCreated(debut, fin);
        stats.prestatairesSuspendus = prestataireDao.countProvidersByStatus(
                KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU);
        stats.prestatairesActifs = prestataireDao.countProvidersByStatus(
                KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE);
        stats.totalPrestataires = utilisateurDao.countUsersByRole(KhadmaContract.ROLE_PRESTATAIRE);

        stats.prestatairesEnAttente = prestataireDao.countProvidersByStatus(
                KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE, debut, fin);
        stats.prestatairesApprouves = prestataireDao.countProvidersByStatus(
                KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE, debut, fin);
        stats.prestatairesSuspendusFiltre = prestataireDao.countProvidersByStatus(
                KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU, debut, fin);
        stats.prestatairesRefuses = prestataireDao.countProvidersByStatus(
                KhadmaContract.PRESTATIAIRE_STATUT_REFUSE, debut, fin);

        stats.reservationsEnAttente = reservationDao.getBookingsCountByStatus(
                KhadmaContract.STATUT_EN_ATTENTE, debut, fin);
        stats.reservationsConfirmees = reservationDao.getBookingsCountByStatus(
                KhadmaContract.STATUT_ACCEPTEE, debut, fin);
        stats.reservationsRefusees = reservationDao.getBookingsCountByStatus(
                KhadmaContract.STATUT_REFUSEE, debut, fin);
        stats.reservationsTerminees = reservationDao.getBookingsCountByStatus(
                KhadmaContract.STATUT_TERMINEE, debut, fin);
        stats.reservationsAnnulees = reservationDao.getBookingsCountByStatus(
                KhadmaContract.STATUT_ANNULEE, debut, fin);
        stats.reservationsTotales = stats.reservationsEnAttente + stats.reservationsConfirmees
                + stats.reservationsRefusees + stats.reservationsTerminees + stats.reservationsAnnulees;
        // Une réservation terminée a forcément été confirmée.
        stats.tauxConfirmation = stats.reservationsTotales == 0 ? 0 : 100.0
                * (stats.reservationsConfirmees + stats.reservationsTerminees) / stats.reservationsTotales;

        stats.noteMoyenneGlobale = avisDao.getAverageRating(debut, fin);
        stats.notesDistribution = avisDao.getRatingDistribution(debut, fin);
        for (int nombre : stats.notesDistribution) {
            stats.nombreAvis += nombre;
        }
        stats.nombreMessages = messageDao.countMessages(debut, fin);
        lireReservationsParMois(stats);

        stats.top = prestataireDao.getTopProviders(5);
        stats.enAttente = lireFileAttente();
        stats.categories = lireRepartitionCategories();
        stats.journal = lireJournal();
        return stats;
    }

    private void lireReservationsParMois(DashboardStats stats) {
        Map<String, Integer> parMois = reservationDao.getBookingsPerMonth(NB_MOIS_GRAPHIQUE);
        stats.moisLabels = new String[parMois.size()];
        stats.moisValeurs = new float[parMois.size()];
        SimpleDateFormat cleMois = new SimpleDateFormat("yyyy-MM", Locale.US);
        SimpleDateFormat libelleMois = new SimpleDateFormat("MMM", Locale.FRENCH);
        int index = 0;
        for (Map.Entry<String, Integer> entree : parMois.entrySet()) {
            String libelle = entree.getKey();
            try {
                libelle = libelleMois.format(cleMois.parse(entree.getKey()));
            } catch (ParseException e) {
                Log.w(TAG, "Mois invalide: " + entree.getKey(), e);
            }
            stats.moisLabels[index] = libelle;
            stats.moisValeurs[index] = entree.getValue();
            index++;
        }
    }

    private List<String> lireFileAttente() {
        List<String> lignes = new ArrayList<>();
        Cursor c = prestataireDao.getProvidersByStatus(KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE);
        try {
            while (c.moveToNext()) {
                lignes.add(c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_NOM)) + " — "
                        + c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_METIER)));
            }
        } finally {
            c.close();
        }
        return lignes;
    }

    private List<String> lireRepartitionCategories() {
        List<String> lignes = new ArrayList<>();
        for (String categorie : new CategorieDao(dbHelper).getCategoryNames()) {
            lignes.add(categorie + " : "
                    + prestataireDao.getApprovedProviders(categorie, null).size());
        }
        return lignes;
    }

    private List<String> lireJournal() {
        List<String> lignes = new ArrayList<>();
        SimpleDateFormat format = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());
        Cursor c = new AdminLogDao(dbHelper).getRecentAdminLogs(10);
        try {
            while (c.moveToNext()) {
                String details = c.getString(5);
                lignes.add(format.format(new Date(c.getLong(6))) + " — " + c.getString(2) + " "
                        + c.getString(3) + " #" + c.getLong(4)
                        + (details == null ? "" : " (" + details + ")"));
            }
        } finally {
            c.close();
        }
        return lignes;
    }

    private void afficherDashboard(DashboardStats stats) {
        afficherKpiCards(stats);
        afficherGraphiques(stats);
        afficherTopPrestataires(stats.top);
        afficherLignes(findViewById(R.id.container_file_attente), stats.enAttente,
                R.string.admin_file_vide,
                v -> startActivity(new Intent(this, AdminProvidersActivity.class)));
        afficherLignes(findViewById(R.id.container_categories), stats.categories,
                R.string.admin_chart_aucune_donnee, null);
        afficherLignes(containerJournalActivite, stats.journal, R.string.admin_journal_vide, null);
        tvJournalVide.setVisibility(View.GONE);
    }

    private void afficherKpiCards(DashboardStats stats) {
        containerKpi.removeAllViews();

        List<String[]> cartes = new ArrayList<>();
        cartes.add(carteKpi(R.string.admin_kpi_utilisateurs_totaux, String.valueOf(stats.totalUtilisateurs)));
        cartes.add(carteKpi(R.string.admin_kpi_clients, String.valueOf(stats.totalClients)));
        cartes.add(carteKpi(R.string.admin_kpi_nouveaux_comptes, String.valueOf(stats.nouveauxUtilisateurs)));
        cartes.add(carteKpi(R.string.admin_kpi_prestataires, String.valueOf(stats.totalPrestataires)));
        cartes.add(carteKpi(R.string.admin_kpi_actifs, String.valueOf(stats.prestatairesActifs)));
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

    private void afficherTopPrestataires(List<Prestataire> top) {
        List<String> lignes = new ArrayList<>();
        for (Prestataire p : top) {
            lignes.add(String.format(Locale.getDefault(), "%s — %s : %.1f / 5 \u2605 (%d)",
                    p.getNom(), p.getMetier(), p.getNoteMoyenne(), p.getNombreAvis()));
        }
        afficherLignes(containerTopPrestataires, lignes, R.string.admin_aucun_prestataire_note, null);
    }

    private void afficherLignes(LinearLayout conteneur, List<String> lignes, int messageVide,
                                View.OnClickListener action) {
        conteneur.removeAllViews();
        conteneur.setVisibility(View.VISIBLE);
        List<String> contenu = lignes.isEmpty()
                ? java.util.Collections.singletonList(getString(messageVide)) : lignes;
        int padH = dim(R.dimen.space_m);
        int padV = dim(R.dimen.space_s);
        for (String ligne : contenu) {
            TextView tv = new TextView(this);
            tv.setText(ligne);
            tv.setTextColor(getColor(R.color.khadma_on_surface));
            tv.setTextSize(14f);
            tv.setBackgroundResource(R.drawable.bg_carte);
            tv.setPadding(padH, padV, padH, padV);
            tv.setOnClickListener(action);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dim(R.dimen.space_xs);
            conteneur.addView(tv, lp);
        }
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
        if (id == R.id.action_admin_actualiser) {
            chargerDashboard();
            return true;
        } else if (id == R.id.action_admin_filtrer_periode) {
            spinnerFiltreTemporel.performClick();
            return true;
        } else if (id == R.id.action_admin_purger_journal) {
            executer(progressChargement, () -> new AdminLogDao(dbHelper)
                            .clearOldAdminLogs(System.currentTimeMillis() - 30 * JOUR_MS),
                    lignes -> {
                        android.widget.Toast.makeText(this, getString(R.string.admin_journal_purge, lignes),
                                android.widget.Toast.LENGTH_SHORT).show();
                        chargerDashboard();
                    });
            return true;
        } else if (id == R.id.action_admin_deconnexion) {
            deconnecter();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (containerKpi != null) {
            chargerDashboard();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FILTRE, filtreActuel);
    }

    private static class DashboardStats {
        int totalUtilisateurs;
        int totalClients;
        int nouveauxUtilisateurs;
        int totalPrestataires;
        int prestatairesActifs;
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
        List<Prestataire> top;
        List<String> enAttente;
        List<String> categories;
        List<String> journal;
    }
}
