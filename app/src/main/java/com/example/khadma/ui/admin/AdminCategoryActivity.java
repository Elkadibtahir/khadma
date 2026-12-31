package com.example.khadma.ui.admin;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.CategorieDao;
import com.example.khadma.data.KhadmaContract;

public class AdminCategoryActivity extends AdminListeActivity {

    private CategorieDao categorieDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!initialiser(savedInstanceState, R.layout.activity_admin_categories,
                R.string.admin_action_categories, R.id.liste_admin_categories,
                R.id.layout_admin_categories_vide, R.id.layout_admin_categories_erreur,
                R.id.progress_admin_categories, R.id.btn_admin_categories_reessayer)) {
            return;
        }
        categorieDao = new CategorieDao(dbHelper);
        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_categorie, null,
                new String[]{KhadmaContract.COL_CATEGORIE_NOM, KhadmaContract.COL_CATEGORIE_DESCRIPTION},
                new int[]{R.id.tv_admin_categorie_nom, R.id.tv_admin_categorie_description}, 0);
        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, view, position, id) -> ouvrirMenu(view, id));
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirMenu(view, id);
            return true;
        });
        findViewById(R.id.btn_admin_categorie_ajouter).setOnClickListener(v -> editer(-1L, "", ""));
    }

    @Override
    protected Cursor requete() {
        return categorieDao.getAllCategories();
    }

    private void ouvrirMenu(View view, long id) {
        String nom;
        String description;
        Cursor c = categorieDao.getCategoryById(id);
        try {
            if (!c.moveToFirst()) {
                return;
            }
            nom = c.getString(1);
            description = c.getString(2);
        } finally {
            c.close();
        }
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add(0, R.string.admin_action_modifier, 0, R.string.admin_action_modifier);
        popup.getMenu().add(0, R.string.admin_action_supprimer, 1, R.string.admin_action_supprimer);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.string.admin_action_modifier) {
                editer(id, nom, description);
            } else {
                confirmerSuppression(id, nom);
            }
            return true;
        });
        popup.show();
    }

    private void editer(long id, String nomActuel, String descriptionActuelle) {
        View vue = getLayoutInflater().inflate(R.layout.dialog_admin_categorie, null);
        EditText etNom = vue.findViewById(R.id.et_admin_categorie_nom);
        EditText etDescription = vue.findViewById(R.id.et_admin_categorie_description);
        etNom.setText(nomActuel);
        etDescription.setText(descriptionActuelle);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(id == -1L ? R.string.admin_action_ajouter_categorie : R.string.admin_action_modifier)
                .setView(vue)
                .setPositiveButton(R.string.btn_enregistrer, null)
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nom = etNom.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            if (nom.isEmpty()) {
                etNom.setError(getString(R.string.error_nom_requis));
                return;
            }
            dialog.dismiss();
            modifier(() -> {
                long cible = id;
                if (id == -1L) {
                    cible = categorieDao.insertCategory(nom, description);
                    if (cible == -1L) {
                        return false;
                    }
                } else if (categorieDao.updateCategory(id, nom, description) != 1) {
                    return false;
                }
                journaliser(id == -1L ? "AJOUT" : "MODIFICATION", "CATEGORIE", cible, nom);
                return true;
            }, id == -1L ? R.string.admin_msg_categorie_ajoutee : R.string.admin_msg_categorie_modifiee,
                    R.string.error_categorie_existante);
        });
    }

    private void confirmerSuppression(long id, String nom) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(R.string.admin_dialog_confirmer_suppression_message)
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) -> modifier(() -> {
                    if (categorieDao.deleteCategory(id) != 1) {
                        return false;
                    }
                    journaliser("SUPPRESSION", "CATEGORIE", id, nom);
                    return true;
                }, R.string.admin_msg_categorie_supprimee, R.string.error_categorie_utilisee))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }
}
