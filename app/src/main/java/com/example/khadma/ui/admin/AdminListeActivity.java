package com.example.khadma.ui.admin;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;

import com.example.khadma.data.AdminLogDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.ui.BaseActivity;

/** Liste administrateur : accès réservé ADMIN, chargement asynchrone et journalisation. */
public abstract class AdminListeActivity extends BaseActivity {

    protected SimpleCursorAdapter adapter;
    protected ListView liste;
    private View vide;
    private View erreur;
    private View progression;

    /** Retourne false (après redirection) si l'utilisateur n'est pas administrateur. */
    protected boolean initialiser(Bundle savedInstanceState, int layout, int titre, int idListe,
                                  int idVide, int idErreur, int idProgression, int idReessayer) {
        setContentView(layout);
        if (!exigerRole(KhadmaContract.ROLE_ADMIN)) {
            return false;
        }
        configurerBarre(titre, true);
        liste = findViewById(idListe);
        vide = findViewById(idVide);
        erreur = findViewById(idErreur);
        progression = findViewById(idProgression);
        View reessayer = findViewById(idReessayer);
        if (reessayer != null) {
            reessayer.setOnClickListener(v -> actualiserListe());
        }
        return true;
    }

    /** Exécutée sur un thread secondaire. */
    protected abstract Cursor requete();

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            actualiserListe();
        }
    }

    protected void actualiserListe() {
        erreur.setVisibility(View.GONE);
        executer(progression, this::requete, curseur -> {
            adapter.changeCursor(curseur);
            afficherListe(liste, vide, curseur.getCount());
        }, e -> erreur.setVisibility(View.VISIBLE));
    }

    /** À appeler depuis la tâche de fond, après une écriture réussie. */
    protected void journaliser(String action, String typeCible, long cibleId, String details) {
        new AdminLogDao(dbHelper).logAdminAction(utilisateur.getId(), action, typeCible, cibleId, details);
    }

    /** Écriture en tâche de fond ; la tâche retourne true si elle a modifié la base. */
    protected void modifier(java.util.concurrent.Callable<Boolean> tache, int messageSucces,
                            int messageRefus) {
        executer(progression, tache, ok -> {
            toast(ok ? messageSucces : messageRefus);
            actualiserListe();
        });
    }

    protected static String champ(Cursor c, String colonne) {
        return c.getString(c.getColumnIndexOrThrow(colonne));
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) {
            adapter.changeCursor(null);
        }
        super.onDestroy();
    }
}
