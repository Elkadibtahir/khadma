package com.example.khadma.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.khadma.R;
import com.example.khadma.api.RemoteApi;
import com.example.khadma.data.AdminLogDao;
import com.example.khadma.data.CategorieDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.modele.Utilisateur;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.Validation;

import java.net.SocketTimeoutException;
import java.util.List;

/**
 * Profil et mot de passe. Un admin peut modifier un autre compte via EXTRA_UTILISATEUR_ID ;
 * les autres utilisateurs ne modifient que le leur.
 */
public class ProfilActivity extends BaseActivity {

    private static final String TAG = "ProfilActivity";

    private Utilisateur cible;
    private Prestataire profil;
    private EditText etNom;
    private EditText etTelephone;
    private EditText etVille;
    private EditText etDescription;
    private EditText etZone;
    private Spinner spinnerMetier;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);
        if (!exigerRole()) {
            return;
        }
        configurerBarre(R.string.title_profil, true);

        long cibleId = utilisateur.getId();
        if (KhadmaContract.ROLE_ADMIN.equals(utilisateur.getRole())) {
            cibleId = getIntent().getLongExtra(IntentKeys.EXTRA_UTILISATEUR_ID, cibleId);
        }
        cible = new UtilisateurDao(dbHelper).getUserById(cibleId);
        if (cible == null) {
            finish();
            return;
        }
        profil = new PrestataireDao(dbHelper).getProviderByUserId(cible.getId());

        etNom = findViewById(R.id.et_profil_nom);
        etTelephone = findViewById(R.id.et_profil_telephone);
        etVille = findViewById(R.id.et_profil_ville);
        etDescription = findViewById(R.id.et_profil_description);
        etZone = findViewById(R.id.et_profil_zone);
        spinnerMetier = findViewById(R.id.spinner_profil_metier);
        ((TextView) findViewById(R.id.tv_profil_email)).setText(cible.getEmail());

        List<String> metiers = new CategorieDao(dbHelper).getCategoryNames();
        ArrayAdapter<String> adaptateur = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, metiers);
        adaptateur.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMetier.setAdapter(adaptateur);

        findViewById(R.id.layout_profil_prestataire)
                .setVisibility(profil == null ? View.GONE : View.VISIBLE);
        // Après une rotation, les champs sont restaurés par Android : ne pas les écraser.
        if (savedInstanceState == null) {
            etNom.setText(cible.getNom());
            etTelephone.setText(cible.getTelephone());
            etVille.setText(cible.getVille());
            if (profil != null) {
                etDescription.setText(profil.getDescription());
                etZone.setText(profil.getZoneIntervention());
                spinnerMetier.setSelection(Math.max(0, metiers.indexOf(profil.getMetier())));
            }
        }

        findViewById(R.id.btn_profil_enregistrer).setOnClickListener(v -> enregistrer());
        View motDePasse = findViewById(R.id.layout_profil_mot_de_passe);
        motDePasse.setVisibility(cible.getId() == utilisateur.getId() ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_profil_mot_de_passe).setOnClickListener(v -> changerMotDePasse());
    }

    @Override
    protected boolean autoriserNonApprouve() {
        return true;
    }

    private void enregistrer() {
        String nom = etNom.getText().toString().trim();
        String telephone = etTelephone.getText().toString().trim();
        String ville = etVille.getText().toString().trim();
        if (nom.isEmpty()) {
            etNom.setError(getString(R.string.error_nom_requis));
            etNom.requestFocus();
            return;
        }
        if (!telephone.isEmpty() && !Validation.telephoneValide(telephone)) {
            etTelephone.setError(getString(R.string.error_telephone_invalide));
            etTelephone.requestFocus();
            return;
        }
        if (profil != null && ville.isEmpty()) {
            etVille.setError(getString(R.string.khadma_error_champ_requis));
            etVille.requestFocus();
            return;
        }
        String metier = spinnerMetier.getSelectedItem() == null
                ? "" : spinnerMetier.getSelectedItem().toString();
        String description = etDescription.getText().toString().trim();
        String zone = etZone.getText().toString().trim();

        Button bouton = findViewById(R.id.btn_profil_enregistrer);
        ProgressBar progression = findViewById(R.id.progress_profil);
        bouton.setEnabled(false);
        executer(progression, () -> {
            new UtilisateurDao(dbHelper).updateUserProfile(cible.getId(), nom, telephone, ville);
            int avertissement = 0;
            if (profil != null) {
                Double latitude = profil.getLatitude();
                Double longitude = profil.getLongitude();
                if (latitude == null || !ville.equalsIgnoreCase(cible.getVille())) {
                    latitude = null;
                    longitude = null;
                    try {
                        double[] position = RemoteApi.geocoder(ville);
                        if (position == null) {
                            avertissement = R.string.geocodage_ville_inconnue;
                        } else {
                            latitude = position[0];
                            longitude = position[1];
                        }
                    } catch (Exception e) {
                        // Repli local : le profil est enregistré sans coordonnées.
                        Log.w(TAG, "Geocodage impossible", e);
                        avertissement = messageReseau(e);
                    }
                }
                new PrestataireDao(dbHelper).updateProviderProfile(profil.getId(), metier,
                        description, zone, latitude, longitude);
            }
            if (cible.getId() != utilisateur.getId()) {
                new AdminLogDao(dbHelper).logAdminAction(utilisateur.getId(), "MODIFICATION",
                        "UTILISATEUR", cible.getId(), nom);
            }
            return avertissement;
        }, avertissement -> {
            toast(R.string.profil_enregistre);
            if (avertissement != 0) {
                Toast.makeText(this, avertissement, Toast.LENGTH_LONG).show();
            }
            finish();
        });
    }

    static int messageReseau(Exception e) {
        if (e instanceof SocketTimeoutException) {
            return R.string.error_network_timeout;
        }
        if (e instanceof RemoteApi.ErreurHttp) {
            return R.string.error_network_http;
        }
        return R.string.error_network_indisponible;
    }

    private void changerMotDePasse() {
        EditText etActuel = findViewById(R.id.et_profil_mot_de_passe_actuel);
        EditText etNouveau = findViewById(R.id.et_profil_mot_de_passe_nouveau);
        String actuel = etActuel.getText().toString();
        String nouveau = etNouveau.getText().toString();
        if (!Validation.motDePasseValide(nouveau)) {
            etNouveau.setError(getString(R.string.error_mot_de_passe_court));
            etNouveau.requestFocus();
            return;
        }
        executer(findViewById(R.id.progress_profil), () -> {
            UtilisateurDao dao = new UtilisateurDao(dbHelper);
            return dao.checkPassword(cible.getId(), actuel) && dao.updatePassword(cible.getId(), nouveau);
        }, ok -> {
            if (ok) {
                etActuel.setText(null);
                etNouveau.setText(null);
                toast(R.string.mot_de_passe_modifie);
            } else {
                etActuel.setError(getString(R.string.error_mot_de_passe_actuel));
                etActuel.requestFocus();
            }
        });
    }
}
