package com.example.khadma;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ProgressBar;

import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Utilisateur;
import com.example.khadma.ui.BaseActivity;
import com.example.khadma.ui.LoginActivity;
import com.example.khadma.util.SessionManager;

public class MainActivity extends BaseActivity {

    private static final long DELAI_SPLASH_MS = 800L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable routage = this::router;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.postDelayed(routage, DELAI_SPLASH_MS);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(routage);
        super.onPause();
    }

    /** La première ouverture crée la base (compte admin et catégories) hors du thread principal. */
    private void router() {
        ProgressBar progression = findViewById(R.id.progress_main);
        executer(progression, () -> {
            long id = SessionManager.getId(this);
            Utilisateur u = id == -1L ? null : new UtilisateurDao(dbHelper).getUserById(id);
            dbHelper.getWritableDatabase();
            return u == null || !u.isActif()
                    ? new Intent(this, LoginActivity.class)
                    : intentAccueil(this, dbHelper, u);
        }, this::ouvrirRacine);
    }
}
