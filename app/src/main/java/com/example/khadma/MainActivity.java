package com.example.khadma;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

import com.example.khadma.data.DonneesDemo;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.ui.AccueilActivity;
import com.example.khadma.ui.LoginActivity;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final long DELAI_SPLASH_MS = 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ProgressBar progressMain;

    private final Runnable routage = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            ouvrirEcranSuivant();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_main);
        progressMain = findViewById(R.id.progress_main);
        progressMain.setVisibility(ProgressBar.VISIBLE);

        KhadmaDbHelper dbHelper = new KhadmaDbHelper(this);
        DonneesDemo.assurerAdmin(dbHelper);
        DonneesDemo.assurerCategories(dbHelper);
        dbHelper.close();
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        handler.removeCallbacks(routage);
        handler.postDelayed(routage, DELAI_SPLASH_MS);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(routage);
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(routage);
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    private void ouvrirEcranSuivant() {
        Intent intent;
        if (SessionManager.estConnecte(this)) {
            if (KhadmaContract.ROLE_ADMIN.equals(SessionManager.getRole(this))) {
                intent = new Intent(this, com.example.khadma.ui.admin.AdminDashboardActivity.class);
            } else {
                intent = new Intent(this, AccueilActivity.class);
            }
            intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ID, SessionManager.getId(this));
            intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_NOM, SessionManager.getNom(this));
            intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_EMAIL, SessionManager.getEmail(this));
            intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ROLE, SessionManager.getRole(this));
        } else {
            intent = new Intent(this, LoginActivity.class);
        }
        startActivity(intent);
        finish();
    }
}
