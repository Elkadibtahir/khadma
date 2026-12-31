package com.example.khadma.ui;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.modele.Utilisateur;
import com.example.khadma.ui.admin.AdminDashboardActivity;
import com.example.khadma.util.SessionManager;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Socle commun : base de données, contrôle d'accès, tâches de fond et barre d'action. */
public abstract class BaseActivity extends AppCompatActivity {

    private static final String TAG = "BaseActivity";

    protected KhadmaDbHelper dbHelper;
    /** Utilisateur connecté, relu dans la base à chaque contrôle d'accès. */
    protected Utilisateur utilisateur;

    private final ExecutorService executeur = Executors.newSingleThreadExecutor();
    private String[] rolesExiges;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new KhadmaDbHelper(this);
    }

    /** Écran à l'accueil d'un utilisateur selon son rôle et, pour un prestataire, son statut. */
    public static Intent intentAccueil(Context context, KhadmaDbHelper dbHelper, Utilisateur u) {
        Class<?> destination = AccueilActivity.class;
        if (KhadmaContract.ROLE_ADMIN.equals(u.getRole())) {
            destination = AdminDashboardActivity.class;
        } else if (KhadmaContract.ROLE_PRESTATAIRE.equals(u.getRole()) && !estApprouve(dbHelper, u)) {
            destination = ProviderPendingActivity.class;
        }
        return new Intent(context, destination);
    }

    private static boolean estApprouve(KhadmaDbHelper dbHelper, Utilisateur u) {
        Prestataire p = new PrestataireDao(dbHelper).getProviderByUserId(u.getId());
        return p != null && KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE.equals(p.getStatut());
    }

    /**
     * À appeler dans onCreate : exige une session active et l'un des rôles donnés
     * (aucun rôle = tout utilisateur connecté). Un prestataire non approuvé est renvoyé
     * vers l'écran d'attente, sauf si l'écran l'autorise (autoriserNonApprouve).
     */
    protected boolean exigerRole(String... roles) {
        rolesExiges = roles;
        return verifierAcces();
    }

    protected boolean autoriserNonApprouve() {
        return false;
    }

    private boolean verifierAcces() {
        long id = SessionManager.getId(this);
        utilisateur = id == -1L ? null : new UtilisateurDao(dbHelper).getUserById(id);
        if (utilisateur == null || !utilisateur.isActif()) {
            deconnecter();
            return false;
        }
        if (!autoriserNonApprouve() && KhadmaContract.ROLE_PRESTATAIRE.equals(utilisateur.getRole())
                && !estApprouve(dbHelper, utilisateur)) {
            ouvrirRacine(new Intent(this, ProviderPendingActivity.class));
            return false;
        }
        if (rolesExiges.length > 0) {
            for (String role : rolesExiges) {
                if (role.equals(utilisateur.getRole())) {
                    return true;
                }
            }
            Toast.makeText(this, R.string.acces_refuse, Toast.LENGTH_SHORT).show();
            ouvrirRacine(intentAccueil(this, dbHelper, utilisateur));
            return false;
        }
        return true;
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (rolesExiges != null) {
            verifierAcces();
        }
    }

    protected void deconnecter() {
        SessionManager.fermerSession(this);
        ouvrirRacine(new Intent(this, LoginActivity.class));
    }

    protected void ouvrirRacine(Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    protected void configurerBarre(int titre, boolean retour) {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(titre);
            getSupportActionBar().setDisplayHomeAsUpEnabled(retour);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    protected <T> void executer(View progression, Callable<T> tache, Consumer<T> surSucces) {
        executer(progression, tache, surSucces, null);
    }

    /** Exécute la tâche sur un thread secondaire puis rend le résultat au thread principal. */
    protected <T> void executer(View progression, Callable<T> tache, Consumer<T> surSucces,
                                Consumer<Exception> surErreur) {
        if (executeur.isShutdown()) {
            return;
        }
        if (progression != null) {
            progression.setVisibility(View.VISIBLE);
        }
        executeur.execute(() -> {
            T resultat = null;
            Exception erreur = null;
            try {
                resultat = tache.call();
                if (resultat instanceof Cursor) {
                    ((Cursor) resultat).getCount();
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec de la tache de fond", e);
                erreur = e;
            }
            final T valeur = resultat;
            final Exception echec = erreur;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (valeur instanceof Cursor) {
                        ((Cursor) valeur).close();
                    }
                    return;
                }
                if (progression != null) {
                    progression.setVisibility(View.GONE);
                }
                if (echec == null) {
                    surSucces.accept(valeur);
                } else if (surErreur != null) {
                    surErreur.accept(echec);
                } else {
                    toast(R.string.error_operation);
                }
            });
        });
    }

    /** Affiche la liste, l'état vide ou rien selon le nombre d'éléments. */
    protected static void afficherListe(ListView liste, View vide, int nombre) {
        liste.setVisibility(nombre == 0 ? View.GONE : View.VISIBLE);
        vide.setVisibility(nombre == 0 ? View.VISIBLE : View.GONE);
    }

    protected void toast(int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        // Fermeture après les tâches en file, pour ne jamais couper une écriture en cours.
        if (dbHelper != null) {
            executeur.execute(dbHelper::close);
        }
        executeur.shutdown();
        super.onDestroy();
    }
}
