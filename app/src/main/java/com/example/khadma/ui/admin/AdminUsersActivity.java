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
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.UtilisateurDao;
import com.example.khadma.util.SessionManager;

public class AdminUsersActivity extends AppCompatActivity {

    private static final String TAG = "AdminUsersActivity";

    private KhadmaDbHelper dbHelper;
    private UtilisateurDao utilisateurDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private ListView liste;
    private View layoutVide;
    private View layoutErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_admin_users);

        dbHelper = new KhadmaDbHelper(this);
        utilisateurDao = new UtilisateurDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        liste = findViewById(R.id.liste_admin_users);
        layoutVide = findViewById(R.id.layout_admin_users_vide);
        layoutErreur = findViewById(R.id.layout_admin_users_erreur);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.admin_action_gestion_utilisateurs);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_user, null,
                new String[]{
                        KhadmaContract.COL_NOM,
                        KhadmaContract.COL_EMAIL,
                        KhadmaContract.COL_ROLE,
                        KhadmaContract.COL_VILLE
                },
                new int[]{
                        R.id.tv_admin_user_nom,
                        R.id.tv_admin_user_email,
                        R.id.tv_admin_user_role,
                        R.id.tv_admin_user_ville
                }, 0);
        adapter.setViewBinder((view, cursor, columnIndex) -> {
            if (view.getId() == R.id.tv_admin_user_role) {
                String role = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_ROLE));
                ((TextView) view).setText(role);
                return true;
            }
            return false;
        });

        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirPopupMenu(view, id);
            return true;
        });

        chargerUsers();
    }

    private void chargerUsers() {
        findViewById(R.id.progress_admin_users).setVisibility(View.VISIBLE);
        liste.setVisibility(View.GONE);
        layoutVide.setVisibility(View.GONE);
        layoutErreur.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = utilisateurDao.lister();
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
                    findViewById(R.id.progress_admin_users).setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement utilisateurs", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_admin_users).setVisibility(View.GONE);
                    liste.setVisibility(View.GONE);
                    layoutVide.setVisibility(View.GONE);
                    layoutErreur.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void ouvrirPopupMenu(View view, long utilisateurId) {
        Cursor curseur = utilisateurDao.trouverParId(utilisateurId);
        try {
            if (!curseur.moveToFirst()) {
                return;
            }
            String nom = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_NOM));
            String role = curseur.getString(curseur.getColumnIndexOrThrow(KhadmaContract.COL_ROLE));

            PopupMenu popup = new PopupMenu(this, view);
            if (!KhadmaContract.ROLE_ADMIN.equals(role)) {
                popup.getMenu().add(KhadmaContract.ROLE_ADMIN.equals(role)
                        ? R.string.admin_action_suspendre
                        : R.string.admin_action_approuver);
                popup.getMenu().add(R.string.admin_action_supprimer);
            }
            popup.setOnMenuItemClickListener(item -> {
                String titre = item.getTitle().toString();
                if (titre.equals(getString(R.string.admin_action_supprimer))) {
                    confirmerSuppression(utilisateurId, nom);
                } else {
                    Toast.makeText(this, "Action de rôle à implémenter.", Toast.LENGTH_SHORT).show();
                }
                return true;
            });
            popup.show();
        } finally {
            curseur.close();
        }
    }

    private void confirmerSuppression(long utilisateurId, String nom) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(getString(R.string.admin_dialog_confirmer_suppression_message))
                .setPositiveButton(R.string.admin_action_supprimer, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            int lignes = utilisateurDao.supprimer(utilisateurId);
                            if (lignes > 0) {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, R.string.admin_msg_utilisateur_supprime,
                                            Toast.LENGTH_SHORT).show();
                                    chargerUsers();
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec suppression utilisateur", e);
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