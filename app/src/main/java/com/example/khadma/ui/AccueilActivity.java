package com.example.khadma.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.receiver.NetworkReceiver;
import com.example.khadma.util.Formats;
import com.example.khadma.util.IntentKeys;

public class AccueilActivity extends BaseActivity {

    private final NetworkReceiver networkReceiver = new NetworkReceiver();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_accueil);
        if (!exigerRole(KhadmaContract.ROLE_CLIENT, KhadmaContract.ROLE_PRESTATAIRE)) {
            return;
        }
        configurerBarre(R.string.title_accueil, false);

        findViewById(R.id.btn_accueil_catalogue).setOnClickListener(v ->
                startActivity(new Intent(this, CatalogueActivity.class)));
        findViewById(R.id.btn_accueil_mes_reservations).setOnClickListener(v ->
                startActivity(new Intent(this, MesReservationsActivity.class)));
        findViewById(R.id.btn_accueil_reservations_recues).setOnClickListener(v ->
                startActivity(new Intent(this, MesReservationsActivity.class)));
        findViewById(R.id.btn_accueil_mes_disponibilites).setOnClickListener(v -> {
            Prestataire p = new PrestataireDao(dbHelper).getProviderByUserId(utilisateur.getId());
            if (p != null) {
                startActivity(new Intent(this, DisponibiliteActivity.class)
                        .putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, p.getId()));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        networkReceiver.enregistrer(this);
        if (utilisateur == null) {
            return;
        }
        boolean prestataire = KhadmaContract.ROLE_PRESTATAIRE.equals(utilisateur.getRole());
        texte(R.id.tv_accueil_bienvenue, getString(R.string.accueil_bienvenue, utilisateur.getNom()));
        texte(R.id.tv_accueil_role, getString(R.string.accueil_role,
                Formats.role(this, utilisateur.getRole())));
        texte(R.id.tv_accueil_email, getString(R.string.accueil_email, utilisateur.getEmail()));
        texte(R.id.tv_accueil_identifiant, getString(R.string.accueil_identifiant,
                String.valueOf(utilisateur.getId())));
        findViewById(R.id.layout_accueil_client).setVisibility(prestataire ? View.GONE : View.VISIBLE);
        findViewById(R.id.layout_accueil_prestataire).setVisibility(prestataire ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onPause() {
        networkReceiver.desenregistrer(this);
        super.onPause();
    }

    private void texte(int id, String valeur) {
        ((TextView) findViewById(id)).setText(valeur);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_accueil, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_accueil_profil) {
            startActivity(new Intent(this, ProfilActivity.class));
            return true;
        } else if (id == R.id.action_accueil_aide) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.aide_titre)
                    .setMessage(R.string.aide_message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return true;
        } else if (id == R.id.action_accueil_deconnexion) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.dialog_deconnexion_titre)
                    .setMessage(R.string.dialog_deconnexion_message)
                    .setPositiveButton(R.string.btn_deconnecter, (d, w) -> deconnecter())
                    .setNegativeButton(R.string.btn_annuler, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
