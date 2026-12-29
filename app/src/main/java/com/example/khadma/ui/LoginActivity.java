package com.example.khadma.ui;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private static final String STATE_EMAIL = "state_email";
    private static final String STATE_ROLE = "state_role";

    private EditText etEmail;
    private EditText etMotDePasse;
    private RadioGroup rgRole;
    private Button btnValider;
    private TextView tvInscription;
    private KhadmaDbHelper dbHelper;
    private UtilisateurDao utilisateurDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_login);

        dbHelper = new KhadmaDbHelper(this);
        utilisateurDao = new UtilisateurDao(dbHelper);

        etEmail = findViewById(R.id.et_login_email);
        etMotDePasse = findViewById(R.id.et_login_mot_de_passe);
        rgRole = findViewById(R.id.rg_login_role);
        btnValider = findViewById(R.id.btn_login_valider);
        tvInscription = findViewById(R.id.tv_login_inscription);

        if (savedInstanceState != null) {
            etEmail.setText(savedInstanceState.getString(STATE_EMAIL, ""));
            if (SessionManager.ROLE_PRESTATAIRE.equals(savedInstanceState.getString(STATE_ROLE))) {
                rgRole.check(R.id.rb_login_prestataire);
            } else {
                rgRole.check(R.id.rb_login_client);
            }
        }

        btnValider.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                seConnecter();
            }
        });

        tvInscription.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });
    }

    private void seConnecter() {
        String email = etEmail.getText().toString().trim();
        String motDePasse = etMotDePasse.getText().toString();

        etEmail.setError(null);
        etMotDePasse.setError(null);

        if (TextUtils.isEmpty(email)) {
            etEmail.setError(getString(R.string.error_email_requis));
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalide));
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(motDePasse)) {
            etMotDePasse.setError(getString(R.string.error_mot_de_passe_requis));
            etMotDePasse.requestFocus();
            return;
        }

        String roleChoisi = (rgRole.getCheckedRadioButtonId() == R.id.rb_login_prestataire)
                ? SessionManager.ROLE_PRESTATAIRE
                : SessionManager.ROLE_CLIENT;

        long idUtilisateur = -1L;
        String nom = null;
        String role = null;

        Cursor cursor = utilisateurDao.trouverParEmail(email);
        try {
            if (cursor.moveToFirst()) {
                idUtilisateur = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
                nom = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOM));
                role = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_ROLE));
            }
        } finally {
            cursor.close();
        }

        if (idUtilisateur == -1L) {
            nom = nomDepuisEmail(email);
            role = roleChoisi;
            idUtilisateur = utilisateurDao.ajouter(nom, email, null, role, null);
            if (idUtilisateur == -1L) {
                Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_LONG).show();
                return;
            }
        }

        String id = String.valueOf(idUtilisateur);
        SessionManager.ouvrirSession(this, id, nom, email, role);

        Class<?> destination = KhadmaContract.ROLE_ADMIN.equals(role)
                ? com.example.khadma.ui.admin.AdminDashboardActivity.class
                : com.example.khadma.ui.AccueilActivity.class;
        Intent intent = new Intent(this, destination);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ID, id);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_NOM, nom);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_EMAIL, email);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ROLE, role);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private String nomDepuisEmail(String email) {
        int arobase = email.indexOf('@');
        String brut = arobase > 0 ? email.substring(0, arobase) : email;
        if (brut.isEmpty()) {
            return getString(R.string.utilisateur_par_defaut);
        }
        return Character.toUpperCase(brut.charAt(0)) + brut.substring(1);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        String role = (rgRole.getCheckedRadioButtonId() == R.id.rb_login_prestataire)
                ? SessionManager.ROLE_PRESTATAIRE
                : SessionManager.ROLE_CLIENT;
        outState.putString(STATE_EMAIL, etEmail.getText().toString().trim());
        outState.putString(STATE_ROLE, role);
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
    }

    @Override
    protected void onPause() {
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
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
