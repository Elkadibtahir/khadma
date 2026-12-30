package com.example.khadma.ui.admin;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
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
import com.example.khadma.util.SessionManager;

public class AdminCategoryActivity extends AppCompatActivity {

    private static final String TAG = "AdminCategoryActivity";

    private KhadmaDbHelper dbHelper;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private ListView liste;
    private View layoutVide;
    private View layoutErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_categories);

        dbHelper = new KhadmaDbHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        Button btnAjouter = findViewById(R.id.btn_admin_categorie_ajouter);
        liste = findViewById(R.id.liste_admin_categories);
        layoutVide = findViewById(R.id.layout_admin_categories_vide);
        layoutErreur = findViewById(R.id.layout_admin_categories_erreur);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.admin_action_categories);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_categorie, null,
                new String[]{
                        KhadmaContract.COL_CATEGORIE_NOM,
                        KhadmaContract.COL_CATEGORIE_DESCRIPTION
                },
                new int[]{
                        R.id.tv_admin_categorie_nom,
                        R.id.tv_admin_categorie_description
                }, 0);
        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirPopupMenu(view, id);
            return true;
        });

        btnAjouter.setOnClickListener(v -> dialogAjouterCategorie());

        chargerCategories();
    }

    private void chargerCategories() {
        findViewById(R.id.progress_admin_categories).setVisibility(View.VISIBLE);
        liste.setVisibility(View.GONE);
        layoutVide.setVisibility(View.GONE);
        layoutErreur.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = dbHelper.getReadableDatabase().query(
                        KhadmaContract.TABLE_CATEGORIES,
                        new String[]{KhadmaContract.COL_ID + " AS _id", KhadmaContract.COL_CATEGORIE_NOM,
                                KhadmaContract.COL_CATEGORIE_DESCRIPTION},
                        null, null, null, null,
                        KhadmaContract.COL_CATEGORIE_NOM + " COLLATE NOCASE");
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
                    findViewById(R.id.progress_admin_categories).setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echek chargement categories", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_admin_categories).setVisibility(View.GONE);
                    liste.setVisibility(View.GONE);
                    layoutVide.setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void dialogAjouterCategorie() {
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View dialogView = inflater.inflate(R.layout.dialog_admin_categorie, null);
        EditText etNom = dialogView.findViewById(R.id.et_admin_categorie_nom);
        EditText etDesc = dialogView.findViewById(R.id.et_admin_categorie_description);

        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_action_ajouter_categorie)
                .setView(dialogView)
                .setPositiveButton(R.string.btn_register_creer, (dialog, which) -> {
                    String nom = etNom.getText().toString().trim();
                    String desc = etDesc.getText().toString().trim();
                    if (nom.isEmpty()) {
                        etNom.setError(getString(R.string.error_nom_requis));
                        etNom.requestFocus();
                        return;
                    }
                    new Thread(() -> {
                        try {
                            ContentValues values = new ContentValues();
                            values.put(KhadmaContract.COL_CATEGORIE_NOM, nom);
                            values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, desc);
                            long resultat = dbHelper.getWritableDatabase().insert(
                                    KhadmaContract.TABLE_CATEGORIES, null, values);
                            if (resultat != -1) {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, R.string.admin_msg_categorie_ajoutee,
                                            Toast.LENGTH_SHORT).show();
                                    chargerCategories();
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec ajout categorie", e);
                        }
                    }).start();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void ouvrirPopupMenu(View view, long categorieId) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add(R.string.admin_action_modifier);
        popup.getMenu().add(R.string.admin_action_supprimer);
        popup.setOnMenuItemClickListener(item -> {
            String titre = item.getTitle().toString();
            if (titre.equals(getString(R.string.admin_action_supprimer))) {
                confirmerSuppression(categorieId);
            } else {
                Toast.makeText(this, "Modification de categorie a implementer.", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        popup.show();
    }

    private void confirmerSuppression(long categorieId) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(R.string.admin_dialog_confirmer_suppression_message)
                .setPositiveButton(R.string.admin_action_supprimer, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            int lignes = dbHelper.getWritableDatabase().delete(
                                    KhadmaContract.TABLE_CATEGORIES,
                                    KhadmaContract.COL_ID + " = ?",
                                    new String[]{String.valueOf(categorieId)});
                            if (lignes > 0) {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, R.string.admin_msg_categorie_supprimee,
                                            Toast.LENGTH_SHORT).show();
                                    chargerCategories();
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec suppression categorie", e);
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