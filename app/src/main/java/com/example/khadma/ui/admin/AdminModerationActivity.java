package com.example.khadma.ui.admin;

import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.AvisDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.util.SessionManager;

public class AdminModerationActivity extends AppCompatActivity {

    private static final String TAG = "AdminModerationActivity";

    private KhadmaDbHelper dbHelper;
    private AvisDao avisDao;
    private PrestataireDao prestataireDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private ListView liste;
    private View layoutVide;
    private View layoutErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_moderation);

        dbHelper = new KhadmaDbHelper(this);
        avisDao = new AvisDao(dbHelper);
        prestataireDao = new PrestataireDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        liste = findViewById(R.id.liste_admin_moderation);
        layoutVide = findViewById(R.id.layout_admin_moderation_vide);
        layoutErreur = findViewById(R.id.layout_admin_moderation_erreur);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.admin_action_moderation);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_avis, null,
                new String[]{
                        KhadmaContract.COL_NOM + " AS nom_client",
                        KhadmaContract.COL_NOTE,
                        KhadmaContract.COL_COMMENTAIRE,
                        KhadmaContract.COL_PRESTATAIRE_ID
                },
                new int[]{
                        R.id.tv_admin_avis_client,
                        R.id.tv_admin_avis_note,
                        R.id.tv_admin_avis_commentaire,
                        R.id.tv_admin_avis_prestataire
                }, 0);
        adapter.setViewBinder((view, cursor, columnIndex) -> {
            if (view.getId() == R.id.tv_admin_avis_note) {
                int note = cursor.getInt(cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOTE));
                ((TextView) view).setText(getString(R.string.item_avis_note_format, (float) note));
                return true;
            }
            if (view.getId() == R.id.tv_admin_avis_prestataire) {
                long prestataireId = cursor.getLong(cursor.getColumnIndexOrThrow(
                        KhadmaContract.COL_PRESTATAIRE_ID));
                Cursor pCursor = prestataireDao.trouverParId(prestataireId);
                try {
                    if (pCursor.moveToFirst()) {
                        String nom = pCursor.getString(pCursor.getColumnIndexOrThrow(KhadmaContract.COL_NOM));
                        ((TextView) view).setText(nom);
                    }
                } finally {
                    pCursor.close();
                }
                return true;
            }
            return false;
        });

        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirPopupMenu(view, id);
            return true;
        });

        chargerAvis();
    }

    private void chargerAvis() {
        findViewById(R.id.progress_admin_moderation).setVisibility(View.VISIBLE);
        liste.setVisibility(View.GONE);
        layoutVide.setVisibility(View.GONE);
        layoutErreur.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = avisDao.lister();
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
                    findViewById(R.id.progress_admin_moderation).setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement avis", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_admin_moderation).setVisibility(View.GONE);
                    liste.setVisibility(View.GONE);
                    layoutVide.setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void ouvrirPopupMenu(View view, long avisId) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add(R.string.admin_action_supprimer);
        popup.setOnMenuItemClickListener(item -> {
            String titre = item.getTitle().toString();
            if (titre.equals(getString(R.string.admin_action_supprimer))) {
                confirmerSuppression(avisId);
            }
            return true;
        });
        popup.show();
    }

    private void confirmerSuppression(long avisId) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(R.string.admin_dialog_confirmer_suppression_message)
                .setPositiveButton(R.string.admin_action_supprimer, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            Cursor curseur = avisDao.trouverParId(avisId);
                            long prestataireId = -1;
                            if (curseur.moveToFirst()) {
                                prestataireId = curseur.getLong(curseur.getColumnIndexOrThrow(
                                        KhadmaContract.COL_PRESTATAIRE_ID));
                            }
                            curseur.close();

                            int lignes = avisDao.supprimer(avisId);
                            if (lignes > 0) {
                                double noteMoyenne = avisDao.calculerNoteMoyenne(prestataireId);
                                int nombreAvis = avisDao.compterParPrestataire(prestataireId);
                                prestataireDao.modifierNoteMoyenne(prestataireId, noteMoyenne, nombreAvis);

                                runOnUiThread(() -> {
                                    Toast.makeText(this, R.string.admin_msg_prestataire_supprime,
                                            Toast.LENGTH_SHORT).show();
                                    chargerAvis();
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec suppression avis", e);
                        }
                    }).start();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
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