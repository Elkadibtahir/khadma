package com.example.khadma.ui.admin;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class AdminProvidersActivity extends AppCompatActivity {

    private static final String TAG = "AdminProvidersActivity";

    private KhadmaDbHelper dbHelper;
    private PrestataireDao prestataireDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private ListView liste;
    private ProgressBar progressBar;
    private View layoutVide;
    private View layoutErreur;

    private String statutFiltre = null;
    private android.widget.Spinner spinnerStatut;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_providers);

        dbHelper = new KhadmaDbHelper(this);
        prestataireDao = new PrestataireDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        liste = findViewById(R.id.liste_admin_providers);
        progressBar = findViewById(R.id.progress_admin_providers);
        layoutVide = findViewById(R.id.layout_admin_providers_vide);
        layoutErreur = findViewById(R.id.layout_admin_providers_erreur);
        spinnerStatut = findViewById(R.id.spinner_admin_providers_statut);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.admin_action_gestion_prestataires);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        String[] statuts = {
                getString(R.string.admin_statut_tous),
                getString(R.string.admin_statut_en_attente),
                getString(R.string.admin_statut_approuves),
                getString(R.string.admin_statut_refuses),
                getString(R.string.admin_statut_suspendus)
        };
        ArrayAdapter<String> adaptateurStatut = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, statuts);
        adaptateurStatut.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatut.setAdapter(adaptateurStatut);
        spinnerStatut.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                switch (position) {
                    case 0: statutFiltre = null; break;
                    case 1: statutFiltre = KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE; break;
                    case 2: statutFiltre = KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE; break;
                    case 3: statutFiltre = KhadmaContract.PRESTATIAIRE_STATUT_REFUSE; break;
                    case 4: statutFiltre = KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU; break;
                }
                chargerProviders();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_provider, null,
                new String[]{
                        KhadmaContract.COL_NOM,
                        KhadmaContract.COL_METIER,
                        KhadmaContract.COL_VILLE,
                        KhadmaContract.COL_STATUT_PRESTATAIRE
                },
                new int[]{
                        R.id.tv_admin_provider_nom,
                        R.id.tv_admin_provider_metier,
                        R.id.tv_admin_provider_ville,
                        R.id.tv_admin_provider_statut
                }, 0);
        adapter.setViewBinder((view, cursor, columnIndex) -> {
            if (view.getId() == R.id.tv_admin_provider_statut) {
                String statut = cursor.getString(cursor.getColumnIndexOrThrow(
                        KhadmaContract.COL_STATUT_PRESTATAIRE));
                ((TextView) view).setText(libelleStatut(statut));
                return true;
            }
            return false;
        });

        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirPopupMenu(view, id);
            return true;
        });

        findViewById(R.id.btn_admin_providers_reessayer).setOnClickListener(v -> chargerProviders());

        chargerProviders();
    }

    private void chargerProviders() {
        progressBar.setVisibility(View.VISIBLE);
        liste.setVisibility(View.GONE);
        layoutVide.setVisibility(View.GONE);
        layoutErreur.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur;
                if (statutFiltre == null) {
                    curseur = prestataireDao.lister();
                } else {
                    curseur = prestataireDao.listerParStatut(statutFiltre);
                }
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    if (curseur.getCount() == 0) {
                        liste.setVisibility(View.GONE);
                        layoutVide.setVisibility(View.VISIBLE);
                    } else {
                        liste.setVisibility(View.VISIBLE);
                        layoutVide.setVisibility(View.GONE);
                    }
                    progressBar.setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement prestataires", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    liste.setVisibility(View.GONE);
                    layoutVide.setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void ouvrirPopupMenu(View view, long prestataireId) {
        Cursor curseur = prestataireDao.trouverParId(prestataireId);
        try {
            if (!curseur.moveToFirst()) {
                return;
            }
            String statut = curseur.getString(curseur.getColumnIndexOrThrow(
                    KhadmaContract.COL_STATUT_PRESTATAIRE));
            String nom = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_NOM));

            PopupMenu popup = new PopupMenu(this, view);
            popup.getMenu().add(R.string.admin_action_approuver);
            popup.getMenu().add(R.string.admin_action_refuser);
            popup.getMenu().add(R.string.admin_action_suspendre);
            popup.getMenu().add(R.string.admin_action_reactiver);
            popup.getMenu().add(R.string.admin_action_modifier);
            popup.getMenu().add(R.string.admin_action_supprimer);

            popup.setOnMenuItemClickListener(item -> {
                String titre = item.getTitle().toString();
                if (titre.equals(getString(R.string.admin_action_approuver))) {
                    changerStatut(prestataireId, KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE,
                            R.string.admin_msg_prestataire_approuve);
                } else if (titre.equals(getString(R.string.admin_action_refuser))) {
                    demanderRefus(prestataireId, nom);
                } else if (titre.equals(getString(R.string.admin_action_suspendre))) {
                    changerStatut(prestataireId, KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU,
                            R.string.admin_msg_prestataire_suspendu);
                } else if (titre.equals(getString(R.string.admin_action_reactiver))) {
                    changerStatut(prestataireId, KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE,
                            R.string.admin_msg_prestataire_reactive);
                } else if (titre.equals(getString(R.string.admin_action_modifier))) {
                    Toast.makeText(this, "Modification non impliquée dans cette version.", Toast.LENGTH_SHORT).show();
                } else if (titre.equals(getString(R.string.admin_action_supprimer))) {
                    confirmerSuppression(prestataireId, nom);
                }
                return true;
            });
            popup.show();
        } finally {
            curseur.close();
        }
    }

    private void changerStatut(long prestataireId, String statut, int messageRes) {
        new Thread(() -> {
            try {
                int lignes = prestataireDao.changerStatut(prestataireId, statut);
                if (lignes > 0) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, getString(messageRes), Toast.LENGTH_SHORT).show();
                        chargerProviders();
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(this,
                            R.string.admin_msg_prestataire_supprime, Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec changement statut", e);
                runOnUiThread(() -> Toast.makeText(this,
                        R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void demanderRefus(long prestataireId, String nom) {
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View dialogView = inflater.inflate(R.layout.dialog_admin_refus, null);
        android.widget.EditText etMotif = dialogView.findViewById(R.id.et_admin_refus_motif);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.admin_dialog_refuser_titre, nom))
                .setView(dialogView)
                .setPositiveButton(R.string.admin_btn_motif_valider, (dialog, which) -> {
                    String motif = etMotif.getText().toString().trim();
                    new Thread(() -> {
                        try {
                            prestataireDao.changerStatut(prestataireId,
                                    KhadmaContract.PRESTATIAIRE_STATUT_REFUSE);
                            runOnUiThread(() -> {
                                Toast.makeText(this, R.string.admin_msg_prestataire_refuse,
                                        Toast.LENGTH_SHORT).show();
                                chargerProviders();
                            });
                        } catch (Exception e) {
                            Log.e(TAG, "Echec refus prestataire", e);
                        }
                    }).start();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void confirmerSuppression(long prestataireId, String nom) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(getString(R.string.admin_dialog_confirmer_suppression_message))
                .setPositiveButton(R.string.admin_action_supprimer, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            int lignes = prestataireDao.supprimer(prestataireId);
                            if (lignes > 0) {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, R.string.admin_msg_prestataire_supprime,
                                            Toast.LENGTH_SHORT).show();
                                    chargerProviders();
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec suppression prestataire", e);
                        }
                    }).start();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private String libelleStatut(String statut) {
        switch (statut) {
            case KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE:
                return getString(R.string.admin_statut_libelle_en_attente);
            case KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE:
                return getString(R.string.admin_statut_libelle_approuve);
            case KhadmaContract.PRESTATIAIRE_STATUT_REFUSE:
                return getString(R.string.admin_statut_libelle_refuse);
            case KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU:
                return getString(R.string.admin_statut_libelle_suspendu);
            default:
                return statut;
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
    protected void onDestroy() {
        if (curseurActuel != null) {
            curseurActuel.close();
        }
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}