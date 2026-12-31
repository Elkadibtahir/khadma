package com.example.khadma.ui.admin;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.modele.Utilisateur;
import com.example.khadma.ui.ProfilActivity;
import com.example.khadma.util.Formats;
import com.example.khadma.util.IntentKeys;

public class AdminUsersActivity extends AdminListeActivity {

    private static final String[] ROLES = {
            KhadmaContract.ROLE_CLIENT, KhadmaContract.ROLE_PRESTATAIRE, KhadmaContract.ROLE_ADMIN
    };

    private UtilisateurDao utilisateurDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!initialiser(savedInstanceState, R.layout.activity_admin_users,
                R.string.admin_action_gestion_utilisateurs, R.id.liste_admin_users,
                R.id.layout_admin_users_vide, R.id.layout_admin_users_erreur,
                R.id.progress_admin_users, R.id.btn_admin_users_reessayer)) {
            return;
        }
        utilisateurDao = new UtilisateurDao(dbHelper);
        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_user, null,
                new String[]{KhadmaContract.COL_NOM, KhadmaContract.COL_EMAIL,
                        KhadmaContract.COL_ROLE, KhadmaContract.COL_VILLE},
                new int[]{R.id.tv_admin_user_nom, R.id.tv_admin_user_email,
                        R.id.tv_admin_user_role, R.id.tv_admin_user_ville}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (view.getId() == R.id.tv_admin_user_role) {
                String role = Formats.role(this, c.getString(column));
                boolean actif = c.getInt(c.getColumnIndexOrThrow(KhadmaContract.COL_ACTIF)) == 1;
                ((TextView) view).setText(actif ? role
                        : getString(R.string.utilisateur_desactive_format, role));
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
    }

    @Override
    protected Cursor requete() {
        return utilisateurDao.getAllUsers();
    }

    private void ouvrirMenu(View view, long id) {
        Utilisateur u = utilisateurDao.getUserById(id);
        if (u == null) {
            return;
        }
        boolean moi = u.getId() == utilisateur.getId();
        PopupMenu popup = new PopupMenu(this, view);
        ajouter(popup, R.string.admin_action_modifier);
        // Un administrateur ne peut ni se rétrograder, ni se désactiver, ni se supprimer.
        if (!moi) {
            ajouter(popup, R.string.admin_action_role);
            ajouter(popup, u.isActif() ? R.string.admin_action_desactiver : R.string.admin_action_activer);
            ajouter(popup, R.string.admin_action_supprimer);
        }
        popup.setOnMenuItemClickListener(item -> {
            int action = item.getItemId();
            if (action == R.string.admin_action_modifier) {
                startActivity(new Intent(this, ProfilActivity.class)
                        .putExtra(IntentKeys.EXTRA_UTILISATEUR_ID, id));
            } else if (action == R.string.admin_action_role) {
                choisirRole(u);
            } else if (action == R.string.admin_action_supprimer) {
                confirmerSuppression(u);
            } else {
                boolean actif = !u.isActif();
                modifier(() -> {
                    if (utilisateurDao.setUserActive(id, actif) != 1) {
                        return false;
                    }
                    journaliser(actif ? "ACTIVATION" : "DESACTIVATION", "UTILISATEUR", id, u.getEmail());
                    return true;
                }, R.string.admin_msg_utilisateur_modifie, R.string.error_operation);
            }
            return true;
        });
        popup.show();
    }

    private static void ajouter(PopupMenu popup, int libelle) {
        popup.getMenu().add(0, libelle, 0, libelle);
    }

    private void choisirRole(Utilisateur u) {
        String[] libelles = new String[ROLES.length];
        for (int i = 0; i < ROLES.length; i++) {
            libelles[i] = Formats.role(this, ROLES[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_action_role)
                .setItems(libelles, (d, choix) -> {
                    String role = ROLES[choix];
                    if (!role.equals(u.getRole())) {
                        modifier(() -> {
                            if (utilisateurDao.updateUserRole(u.getId(), role) != 1) {
                                return false;
                            }
                            journaliser("ROLE " + role, "UTILISATEUR", u.getId(), u.getEmail());
                            return true;
                        }, R.string.admin_msg_utilisateur_modifie, R.string.error_operation);
                    }
                })
                .show();
    }

    private void confirmerSuppression(Utilisateur u) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(getString(R.string.admin_dialog_supprimer_utilisateur, u.getNom()))
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) -> modifier(() -> {
                    if (utilisateurDao.deleteUser(u.getId()) != 1) {
                        return false;
                    }
                    journaliser("SUPPRESSION", "UTILISATEUR", u.getId(), u.getEmail());
                    return true;
                }, R.string.admin_msg_utilisateur_supprime, R.string.error_operation))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }
}
