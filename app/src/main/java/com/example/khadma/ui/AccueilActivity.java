package com.example.khadma.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.receiver.NetworkReceiver;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class AccueilActivity extends AppCompatActivity {

    private static final String TAG = "AccueilActivity";

    private Toolbar toolbar;
    private TextView tvBienvenue;
    private TextView tvRole;
    private TextView tvEmail;
    private TextView tvIdentifiant;
    private View groupeClient;
    private View groupePrestataire;
    private Button btnCatalogue;
    private Button btnMesReservations;
    private Button btnMesDisponibilites;

    private NetworkReceiver networkReceiver;
    private IntentFilter networkFilter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        String id = getIntent().getStringExtra(IntentKeys.EXTRA_UTILISATEUR_ID);
        String nom = getIntent().getStringExtra(IntentKeys.EXTRA_UTILISATEUR_NOM);
        String email = getIntent().getStringExtra(IntentKeys.EXTRA_UTILISATEUR_EMAIL);
        String role = getIntent().getStringExtra(IntentKeys.EXTRA_UTILISATEUR_ROLE);

        if (TextUtils.isEmpty(id)) {
            id = SessionManager.getId(this);
        }
        if (TextUtils.isEmpty(nom)) {
            nom = SessionManager.getNom(this);
        }
        if (TextUtils.isEmpty(email)) {
            email = SessionManager.getEmail(this);
        }
        if (TextUtils.isEmpty(role)) {
            role = SessionManager.getRole(this);
        }
        if (TextUtils.isEmpty(id)) {
            redirigerVersLogin();
            return;
        }
        if (!SessionManager.ROLE_PRESTATAIRE.equals(role)) {
            role = SessionManager.ROLE_CLIENT;
        }

        setContentView(R.layout.activity_accueil);

        toolbar = findViewById(R.id.toolbar);
        tvBienvenue = findViewById(R.id.tv_accueil_bienvenue);
        tvRole = findViewById(R.id.tv_accueil_role);
        tvEmail = findViewById(R.id.tv_accueil_email);
        tvIdentifiant = findViewById(R.id.tv_accueil_identifiant);
        groupeClient = findViewById(R.id.layout_accueil_client);
        groupePrestataire = findViewById(R.id.layout_accueil_prestataire);
        btnCatalogue = findViewById(R.id.btn_accueil_catalogue);
        btnMesReservations = findViewById(R.id.btn_accueil_mes_reservations);
        btnMesDisponibilites = findViewById(R.id.btn_accueil_mes_disponibilites);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_accueil);
        }

        String nomAffiche = TextUtils.isEmpty(nom) ? getString(R.string.utilisateur_par_defaut) : nom;
        String emailAffiche = TextUtils.isEmpty(email) ? getString(R.string.valeur_inconnue) : email;
        int libelleRole = SessionManager.ROLE_PRESTATAIRE.equals(role)
                ? R.string.role_prestataire
                : R.string.role_client;

        tvBienvenue.setText(getString(R.string.accueil_bienvenue, nomAffiche));
        tvRole.setText(getString(R.string.accueil_role, getString(libelleRole)));
        tvEmail.setText(getString(R.string.accueil_email, emailAffiche));
        tvIdentifiant.setText(getString(R.string.accueil_identifiant, id));

        if (SessionManager.ROLE_PRESTATAIRE.equals(role)) {
            groupeClient.setVisibility(View.GONE);
            groupePrestataire.setVisibility(View.VISIBLE);
        } else {
            groupeClient.setVisibility(View.VISIBLE);
            groupePrestataire.setVisibility(View.GONE);
        }

        btnCatalogue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AccueilActivity.this, CatalogueActivity.class));
            }
        });

        btnMesReservations.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AccueilActivity.this, MesReservationsActivity.class));
            }
        });

        btnMesDisponibilites.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String idStr = SessionManager.getId(AccueilActivity.this);
                if (idStr == null || idStr.isEmpty()) {
                    Toast.makeText(AccueilActivity.this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
                    return;
                }
                long prestataireId = -1L;
                KhadmaDbHelper dbHelper = new KhadmaDbHelper(AccueilActivity.this);
                Cursor curseur = new PrestataireDao(dbHelper).trouverParUtilisateurId(Long.parseLong(idStr));
                try {
                    if (curseur.moveToFirst()) {
                        prestataireId = curseur.getLong(curseur.getColumnIndexOrThrow("_id"));
                    }
                } finally {
                    curseur.close();
                    dbHelper.close();
                }
                if (prestataireId == -1L) {
                    Toast.makeText(AccueilActivity.this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(AccueilActivity.this, DisponibiliteActivity.class);
                intent.putExtra("extra_prestataire_id", prestataireId);
                startActivity(intent);
            }
        });

        networkReceiver = new NetworkReceiver();
        networkFilter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_accueil, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_accueil_filtrer) {
            startActivity(new Intent(AccueilActivity.this, CatalogueActivity.class));
            return true;
        } else if (id == R.id.action_accueil_rafraichir) {
            startActivity(new Intent(AccueilActivity.this, CatalogueActivity.class));
            return true;
        } else if (id == R.id.action_accueil_changer_role) {
            confirmerChangementRole();
            return true;
        } else if (id == R.id.action_accueil_aide) {
            afficherAide();
            return true;
        } else if (id == R.id.action_accueil_deconnexion) {
            confirmerDeconnexion();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmerChangementRole() {
        String currentRole = SessionManager.getRole(this);
        String targetRole = SessionManager.ROLE_PRESTATAIRE.equals(currentRole)
                ? SessionManager.ROLE_CLIENT
                : SessionManager.ROLE_PRESTATAIRE;
        String cible = SessionManager.ROLE_PRESTATAIRE.equals(targetRole)
                ? getString(R.string.role_prestataire)
                : getString(R.string.role_client);
        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_changer_role)
                .setMessage(getString(R.string.role_change_confirm, cible))
                .setPositiveButton(R.string.btn_deconnecter, (dialog, which) -> {
                    SessionManager.ouvrirSession(this,
                            SessionManager.getId(this),
                            SessionManager.getNom(this),
                            SessionManager.getEmail(this),
                            targetRole);
                    recreate();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void afficherAide() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.aide_titre)
                .setMessage(R.string.aide_message)
                .setPositiveButton(R.string.btn_annuler, null)
                .show();
    }

    private void confirmerDeconnexion() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_deconnexion_titre)
                .setMessage(R.string.dialog_deconnexion_message)
                .setPositiveButton(R.string.btn_deconnecter, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        seDeconnecter();
                    }
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void seDeconnecter() {
        SessionManager.fermerSession(this);
        redirigerVersLogin();
    }

    private void redirigerVersLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        registerReceiver(networkReceiver, networkFilter);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        try {
            unregisterReceiver(networkReceiver);
        } catch (Exception e) {
            Log.w(TAG, "Receiver already unregistered", e);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
