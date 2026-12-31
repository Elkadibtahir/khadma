package com.example.khadma.ui.admin;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.ui.ProfilActivity;
import com.example.khadma.ui.ProviderDetailActivity;
import com.example.khadma.util.Formats;
import com.example.khadma.util.IntentKeys;

public class AdminProvidersActivity extends AdminListeActivity {

    private static final String[] FILTRES = {
            null,
            KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE,
            KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE,
            KhadmaContract.PRESTATIAIRE_STATUT_REFUSE,
            KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU
    };

    private PrestataireDao prestataireDao;
    private volatile String statutFiltre;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!initialiser(savedInstanceState, R.layout.activity_admin_providers,
                R.string.admin_action_gestion_prestataires, R.id.liste_admin_providers,
                R.id.layout_admin_providers_vide, R.id.layout_admin_providers_erreur,
                R.id.progress_admin_providers, R.id.btn_admin_providers_reessayer)) {
            return;
        }
        prestataireDao = new PrestataireDao(dbHelper);

        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_provider, null,
                new String[]{KhadmaContract.COL_NOM, KhadmaContract.COL_METIER,
                        KhadmaContract.COL_VILLE, KhadmaContract.COL_STATUT_PRESTATAIRE},
                new int[]{R.id.tv_admin_provider_nom, R.id.tv_admin_provider_metier,
                        R.id.tv_admin_provider_ville, R.id.tv_admin_provider_statut}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (view.getId() == R.id.tv_admin_provider_statut) {
                ((TextView) view).setText(Formats.statutPrestataire(this, c.getString(column)));
                return true;
            }
            return false;
        });
        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, view, position, id) -> ouvrirMenu(view, id));
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirMenu(view, id);
            return true;
        });

        String[] libelles = {
                getString(R.string.admin_statut_tous),
                getString(R.string.admin_statut_en_attente),
                getString(R.string.admin_statut_approuves),
                getString(R.string.admin_statut_refuses),
                getString(R.string.admin_statut_suspendus)
        };
        ArrayAdapter<String> adaptateur = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, libelles);
        adaptateur.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        Spinner spinner = findViewById(R.id.spinner_admin_providers_statut);
        spinner.setAdapter(adaptateur);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                statutFiltre = FILTRES[position];
                actualiserListe();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    @Override
    protected Cursor requete() {
        return statutFiltre == null ? prestataireDao.getAllProviders()
                : prestataireDao.getProvidersByStatus(statutFiltre);
    }

    private void ouvrirMenu(View view, long id) {
        Prestataire p = prestataireDao.getProviderById(id);
        if (p == null) {
            return;
        }
        String statut = p.getStatut();
        PopupMenu popup = new PopupMenu(this, view);
        ajouter(popup, R.string.admin_action_voir);
        if (!KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE.equals(statut)) {
            ajouter(popup, KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU.equals(statut)
                    ? R.string.admin_action_reactiver : R.string.admin_action_approuver);
        }
        if (KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE.equals(statut)) {
            ajouter(popup, R.string.admin_action_refuser);
        }
        if (KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE.equals(statut)) {
            ajouter(popup, R.string.admin_action_suspendre);
        }
        ajouter(popup, R.string.admin_action_modifier);
        ajouter(popup, R.string.admin_action_supprimer);

        popup.setOnMenuItemClickListener(item -> {
            int action = item.getItemId();
            if (action == R.string.admin_action_voir) {
                startActivity(new Intent(this, ProviderDetailActivity.class)
                        .putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, id));
            } else if (action == R.string.admin_action_approuver
                    || action == R.string.admin_action_reactiver) {
                changerStatut(p, KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE, null);
            } else if (action == R.string.admin_action_refuser) {
                demanderMotif(p, KhadmaContract.PRESTATIAIRE_STATUT_REFUSE);
            } else if (action == R.string.admin_action_suspendre) {
                demanderMotif(p, KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU);
            } else if (action == R.string.admin_action_modifier) {
                startActivity(new Intent(this, ProfilActivity.class)
                        .putExtra(IntentKeys.EXTRA_UTILISATEUR_ID, p.getUtilisateurId()));
            } else {
                confirmerSuppression(p);
            }
            return true;
        });
        popup.show();
    }

    /** L'identifiant de ressource du libellé sert d'identifiant d'entrée de menu. */
    private static void ajouter(PopupMenu popup, int libelle) {
        popup.getMenu().add(0, libelle, 0, libelle);
    }

    private void changerStatut(Prestataire p, String statut, String motif) {
        modifier(() -> {
            if (prestataireDao.updateProviderStatus(p.getId(), statut, motif) != 1) {
                return false;
            }
            journaliser("STATUT " + statut, "PRESTATAIRE", p.getId(),
                    motif == null || motif.isEmpty() ? p.getNom() : p.getNom() + " : " + motif);
            return true;
        }, R.string.admin_msg_statut_modifie, R.string.error_operation);
    }

    private void demanderMotif(Prestataire p, String statut) {
        View vue = getLayoutInflater().inflate(R.layout.dialog_admin_refus, null);
        EditText etMotif = vue.findViewById(R.id.et_admin_refus_motif);
        new AlertDialog.Builder(this)
                .setTitle(p.getNom() + " — " + Formats.statutPrestataire(this, statut))
                .setView(vue)
                .setPositiveButton(R.string.admin_btn_motif_valider, (d, w) ->
                        changerStatut(p, statut, etMotif.getText().toString().trim()))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void confirmerSuppression(Prestataire p) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(getString(R.string.admin_dialog_supprimer_prestataire, p.getNom()))
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) -> modifier(() -> {
                    if (prestataireDao.deleteProvider(p.getId()) != 1) {
                        return false;
                    }
                    journaliser("SUPPRESSION", "PRESTATAIRE", p.getId(), p.getNom());
                    return true;
                }, R.string.admin_msg_prestataire_supprime, R.string.error_operation))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }
}
