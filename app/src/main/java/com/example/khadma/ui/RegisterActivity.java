package com.example.khadma.ui;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";
    private static final String STATE_NOM = "state_nom";
    private static final String STATE_EMAIL = "state_email";
    private static final String STATE_ROLE = "state_role";
    private static final int LONGUEUR_MIN_MOT_DE_PASSE = 6;

    private Toolbar toolbar;
    private EditText etNom;
    private EditText etEmail;
    private EditText etMotDePasse;
    private EditText etConfirmation;
    private RadioGroup rgRole;
    private Button btnCreer;
    private TextView tvConnexion;
    private KhadmaDbHelper dbHelper;
    private UtilisateurDao utilisateurDao;
    private PrestataireDao prestataireDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_register);

        dbHelper = new KhadmaDbHelper(this);
        utilisateurDao = new UtilisateurDao(dbHelper);
        prestataireDao = new PrestataireDao(dbHelper);

        toolbar = findViewById(R.id.toolbar);
        etNom = findViewById(R.id.et_register_nom);
        etEmail = findViewById(R.id.et_register_email);
        etMotDePasse = findViewById(R.id.et_register_mot_de_passe);
        etConfirmation = findViewById(R.id.et_register_confirmation);
        rgRole = findViewById(R.id.rg_register_role);
        btnCreer = findViewById(R.id.btn_register_creer);
        tvConnexion = findViewById(R.id.tv_register_connexion);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_register);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        if (savedInstanceState != null) {
            etNom.setText(savedInstanceState.getString(STATE_NOM, ""));
            etEmail.setText(savedInstanceState.getString(STATE_EMAIL, ""));
            if (SessionManager.ROLE_PRESTATAIRE.equals(savedInstanceState.getString(STATE_ROLE))) {
                rgRole.check(R.id.rb_register_prestataire);
            } else {
                rgRole.check(R.id.rb_register_client);
            }
        }

        btnCreer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                creerCompte();
            }
        });

        tvConnexion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void creerCompte() {
        String nom = etNom.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String motDePasse = etMotDePasse.getText().toString();
        String confirmation = etConfirmation.getText().toString();

        etNom.setError(null);
        etEmail.setError(null);
        etMotDePasse.setError(null);
        etConfirmation.setError(null);

        if (TextUtils.isEmpty(nom)) {
            etNom.setError(getString(R.string.error_nom_requis));
            etNom.requestFocus();
            return;
        }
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
        if (motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            etMotDePasse.setError(getString(R.string.error_mot_de_passe_court));
            etMotDePasse.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(confirmation)) {
            etConfirmation.setError(getString(R.string.error_confirmation_requise));
            etConfirmation.requestFocus();
            return;
        }
        if (!motDePasse.equals(confirmation)) {
            etConfirmation.setError(getString(R.string.error_confirmation_differente));
            etConfirmation.requestFocus();
            return;
        }

        String role = (rgRole.getCheckedRadioButtonId() == R.id.rb_register_prestataire)
                ? SessionManager.ROLE_PRESTATAIRE
                : SessionManager.ROLE_CLIENT;

        if (emailExiste(email)) {
            etEmail.setError(getString(R.string.error_email_deja_utilise));
            etEmail.requestFocus();
            return;
        }

        long idUtilisateur = utilisateurDao.ajouter(nom, email, null, role, null);
        if (idUtilisateur == -1L) {
            Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_LONG).show();
            return;
        }

        if (SessionManager.ROLE_PRESTATAIRE.equals(role)) {
            prestataireDao.ajouter(idUtilisateur, null, null, null, null, null);
        }

        String id = String.valueOf(idUtilisateur);
        SessionManager.ouvrirSession(this, id, nom, email, role);

        Class<?> destination;
        if (KhadmaContract.ROLE_ADMIN.equals(role)) {
            destination = com.example.khadma.ui.admin.AdminDashboardActivity.class;
        } else if (SessionManager.ROLE_PRESTATAIRE.equals(role)) {
            destination = com.example.khadma.ui.ProviderPendingActivity.class;
        } else {
            destination = com.example.khadma.ui.AccueilActivity.class;
        }
        Intent intent = new Intent(this, destination);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ID, id);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_NOM, nom);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_EMAIL, email);
        intent.putExtra(IntentKeys.EXTRA_UTILISATEUR_ROLE, role);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean emailExiste(String email) {
        Cursor cursor = utilisateurDao.trouverParEmail(email);
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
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
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        String role = (rgRole.getCheckedRadioButtonId() == R.id.rb_register_prestataire)
                ? SessionManager.ROLE_PRESTATAIRE
                : SessionManager.ROLE_CLIENT;
        outState.putString(STATE_NOM, etNom.getText().toString().trim());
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
