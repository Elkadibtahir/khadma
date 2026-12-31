package com.example.khadma.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;

/** Écran des prestataires EN_ATTENTE, REFUSE ou SUSPENDU. */
public class ProviderPendingActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_pending);
        if (!exigerRole(KhadmaContract.ROLE_PRESTATAIRE)) {
            return;
        }
        configurerBarre(R.string.provider_pending_titre, false);
        findViewById(R.id.btn_pending_deconnexion).setOnClickListener(v -> deconnecter());
        findViewById(R.id.btn_pending_profil).setOnClickListener(v ->
                startActivity(new Intent(this, ProfilActivity.class)));
        findViewById(R.id.btn_pending_actualiser).setOnClickListener(v -> actualiser());
    }

    @Override
    protected boolean autoriserNonApprouve() {
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (utilisateur != null) {
            actualiser();
        }
    }

    private void actualiser() {
        Prestataire p = new PrestataireDao(dbHelper).getProviderByUserId(utilisateur.getId());
        String statut = p == null ? KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE : p.getStatut();
        if (KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE.equals(statut)) {
            ouvrirRacine(new Intent(this, AccueilActivity.class));
            return;
        }
        int titre = R.string.provider_pending_titre;
        int message = R.string.provider_pending_message;
        String icone = "⏳";
        if (KhadmaContract.PRESTATIAIRE_STATUT_REFUSE.equals(statut)) {
            titre = R.string.provider_refuse_titre;
            message = R.string.provider_refuse_message;
            icone = "✖";
        } else if (KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU.equals(statut)) {
            titre = R.string.provider_suspendu_titre;
            message = R.string.provider_suspendu_message;
            icone = "⛔";
        }
        ((TextView) findViewById(R.id.tv_pending_icon)).setText(icone);
        ((TextView) findViewById(R.id.tv_pending_titre)).setText(titre);
        ((TextView) findViewById(R.id.tv_pending_message)).setText(message);
        String motif = p == null ? null : p.getMotifStatut();
        ((TextView) findViewById(R.id.tv_pending_detail)).setText(motif == null || motif.isEmpty()
                ? getString(R.string.provider_pending_detail)
                : getString(R.string.provider_motif, motif));
        setTitle(titre);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(titre);
        }
    }
}
