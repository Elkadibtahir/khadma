package com.example.khadma.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;

import com.example.khadma.R;
import com.example.khadma.data.CategorieDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Utilisateur;
import com.example.khadma.util.SessionManager;
import com.example.khadma.util.Validation;

import java.util.List;

public class RegisterActivity extends BaseActivity {

    private EditText etNom;
    private EditText etEmail;
    private EditText etTelephone;
    private EditText etVille;
    private EditText etMotDePasse;
    private EditText etConfirmation;
    private EditText etDescription;
    private EditText etZone;
    private RadioGroup rgRole;
    private Spinner spinnerMetier;
    private Button btnCreer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        configurerBarre(R.string.title_register, true);

        etNom = findViewById(R.id.et_register_nom);
        etEmail = findViewById(R.id.et_register_email);
        etTelephone = findViewById(R.id.et_register_telephone);
        etVille = findViewById(R.id.et_register_ville);
        etMotDePasse = findViewById(R.id.et_register_mot_de_passe);
        etConfirmation = findViewById(R.id.et_register_confirmation);
        etDescription = findViewById(R.id.et_register_description);
        etZone = findViewById(R.id.et_register_zone);
        rgRole = findViewById(R.id.rg_register_role);
        spinnerMetier = findViewById(R.id.spinner_register_metier);
        btnCreer = findViewById(R.id.btn_register_creer);

        List<String> metiers = new CategorieDao(dbHelper).getCategoryNames();
        ArrayAdapter<String> adaptateur = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, metiers);
        adaptateur.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMetier.setAdapter(adaptateur);

        View champsPrestataire = findViewById(R.id.layout_register_prestataire);
        rgRole.setOnCheckedChangeListener((groupe, id) -> champsPrestataire.setVisibility(
                id == R.id.rb_register_prestataire ? View.VISIBLE : View.GONE));

        btnCreer.setOnClickListener(v -> creerCompte());
        findViewById(R.id.tv_register_connexion).setOnClickListener(v -> finish());
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        // Après restauration (rotation), réaligner la visibilité sur le rôle coché.
        findViewById(R.id.layout_register_prestataire).setVisibility(
                rgRole.getCheckedRadioButtonId() == R.id.rb_register_prestataire
                        ? View.VISIBLE : View.GONE);
    }

    private static String texte(EditText champ) {
        return champ.getText().toString().trim();
    }

    private boolean refuser(EditText champ, int message) {
        champ.setError(getString(message));
        champ.requestFocus();
        return false;
    }

    private boolean saisieValide(boolean prestataire) {
        if (texte(etNom).isEmpty()) {
            return refuser(etNom, R.string.error_nom_requis);
        }
        if (!Validation.emailValide(texte(etEmail))) {
            return refuser(etEmail, R.string.error_email_invalide);
        }
        if (!Validation.telephoneValide(texte(etTelephone))) {
            return refuser(etTelephone, R.string.error_telephone_invalide);
        }
        if (prestataire && texte(etVille).isEmpty()) {
            return refuser(etVille, R.string.khadma_error_champ_requis);
        }
        if (!Validation.motDePasseValide(etMotDePasse.getText().toString())) {
            return refuser(etMotDePasse, R.string.error_mot_de_passe_court);
        }
        if (!etMotDePasse.getText().toString().equals(etConfirmation.getText().toString())) {
            return refuser(etConfirmation, R.string.error_confirmation_differente);
        }
        if (prestataire && spinnerMetier.getSelectedItem() == null) {
            toast(R.string.error_aucune_categorie);
            return false;
        }
        return true;
    }

    private void creerCompte() {
        boolean prestataire = rgRole.getCheckedRadioButtonId() == R.id.rb_register_prestataire;
        if (!saisieValide(prestataire)) {
            return;
        }
        String nom = texte(etNom);
        String email = texte(etEmail);
        String telephone = texte(etTelephone);
        String ville = texte(etVille);
        String motDePasse = etMotDePasse.getText().toString();
        String role = prestataire ? KhadmaContract.ROLE_PRESTATAIRE : KhadmaContract.ROLE_CLIENT;
        String metier = prestataire ? spinnerMetier.getSelectedItem().toString() : null;
        String description = texte(etDescription);
        String zone = texte(etZone);

        ProgressBar progression = findViewById(R.id.progress_register);
        btnCreer.setEnabled(false);
        executer(progression, () -> {
            UtilisateurDao dao = new UtilisateurDao(dbHelper);
            if (dao.getUserByEmail(email) != null) {
                return null;
            }
            long id = dao.registerUser(nom, email, motDePasse, telephone, ville, role,
                    metier, description, zone);
            if (id == -1L) {
                throw new IllegalStateException("Inscription refusee");
            }
            return dao.getUserById(id);
        }, (Utilisateur u) -> {
            btnCreer.setEnabled(true);
            if (u == null) {
                refuser(etEmail, R.string.error_email_deja_utilise);
                return;
            }
            SessionManager.ouvrirSession(this, u.getId());
            ouvrirRacine(intentAccueil(this, dbHelper, u));
        });
    }
}
