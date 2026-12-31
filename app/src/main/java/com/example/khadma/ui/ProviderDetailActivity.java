package com.example.khadma.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.IntentUtils;

public class ProviderDetailActivity extends BaseActivity {

    private long prestataireId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_detail);
        if (!exigerRole()) {
            return;
        }
        configurerBarre(R.string.title_provider_detail, true);
        prestataireId = getIntent().getLongExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, -1L);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (utilisateur == null) {
            return;
        }
        Prestataire p = new PrestataireDao(dbHelper).getProviderById(prestataireId);
        // Un prestataire non approuvé n'est consultable que par l'administrateur.
        if (p == null || (!KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE.equals(p.getStatut())
                && !KhadmaContract.ROLE_ADMIN.equals(utilisateur.getRole()))) {
            toast(R.string.detail_introuvable);
            finish();
            return;
        }
        afficher(p);
    }

    private void afficher(Prestataire p) {
        texte(R.id.tv_detail_nom, ou(p.getNom()));
        texte(R.id.tv_detail_note, p.getNombreAvis() > 0
                ? getString(R.string.detail_note_format, p.getNoteMoyenne(), p.getNombreAvis())
                : getString(R.string.detail_nouveau));
        texte(R.id.tv_detail_metier, getString(R.string.detail_metier_format, ou(p.getMetier())));
        texte(R.id.tv_detail_ville, getString(R.string.detail_ville_format, ou(p.getVille())));
        texte(R.id.tv_detail_zone, getString(R.string.detail_zone_format, ou(p.getZoneIntervention())));
        texte(R.id.tv_detail_telephone,
                getString(R.string.detail_telephone_format, ou(p.getTelephone())));
        texte(R.id.tv_detail_email, getString(R.string.detail_email_format, ou(p.getEmail())));
        texte(R.id.tv_detail_description, ou(p.getDescription()));

        findViewById(R.id.btn_detail_appeler).setOnClickListener(v ->
                IntentUtils.appeler(this, p.getTelephone()));
        findViewById(R.id.btn_detail_partager).setOnClickListener(v ->
                IntentUtils.partager(this, p.getNom(), getString(R.string.partage_prestataire,
                        p.getNom(), ou(p.getMetier()), ou(p.getVille()), ou(p.getTelephone()))));
        findViewById(R.id.btn_detail_avis).setOnClickListener(v ->
                startActivity(new Intent(this, AvisActivity.class)
                        .putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, p.getId())));
        View reserver = findViewById(R.id.btn_detail_reserver);
        reserver.setVisibility(KhadmaContract.ROLE_CLIENT.equals(utilisateur.getRole())
                ? View.VISIBLE : View.GONE);
        reserver.setOnClickListener(v -> startActivity(new Intent(this, ReservationActivity.class)
                .putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, p.getId())));
    }

    private void texte(int id, String valeur) {
        ((TextView) findViewById(id)).setText(valeur);
    }

    private String ou(String valeur) {
        return TextUtils.isEmpty(valeur) ? getString(R.string.valeur_inconnue) : valeur;
    }
}
