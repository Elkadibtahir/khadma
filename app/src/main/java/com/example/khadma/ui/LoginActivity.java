package com.example.khadma.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;

import com.example.khadma.R;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Utilisateur;
import com.example.khadma.util.SessionManager;
import com.example.khadma.util.Validation;

public class LoginActivity extends BaseActivity {

    private EditText etEmail;
    private EditText etMotDePasse;
    private Button btnValider;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.et_login_email);
        etMotDePasse = findViewById(R.id.et_login_mot_de_passe);
        btnValider = findViewById(R.id.btn_login_valider);
        btnValider.setOnClickListener(v -> seConnecter());
        findViewById(R.id.tv_login_inscription).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void seConnecter() {
        String email = etEmail.getText().toString().trim();
        String motDePasse = etMotDePasse.getText().toString();

        if (!Validation.emailValide(email)) {
            etEmail.setError(getString(R.string.error_email_invalide));
            etEmail.requestFocus();
            return;
        }
        if (motDePasse.isEmpty()) {
            etMotDePasse.setError(getString(R.string.error_mot_de_passe_requis));
            etMotDePasse.requestFocus();
            return;
        }

        ProgressBar progression = findViewById(R.id.progress_login);
        btnValider.setEnabled(false);
        executer(progression, () -> new UtilisateurDao(dbHelper).authenticateUser(email, motDePasse),
                this::terminerConnexion);
    }

    private void terminerConnexion(Utilisateur u) {
        btnValider.setEnabled(true);
        if (u == null) {
            toast(R.string.error_identifiants);
        } else if (!u.isActif()) {
            toast(R.string.error_compte_desactive);
        } else {
            SessionManager.ouvrirSession(this, u.getId());
            ouvrirRacine(intentAccueil(this, dbHelper, u));
        }
    }
}
