package com.example.khadma.ui;

import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RatingBar;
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
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class AvisActivity extends AppCompatActivity {

    private static final String TAG = "AvisActivity";

    private long reservationId;
    private long providerId;
    private long clientId;

    private KhadmaDbHelper dbHelper;
    private AvisDao avisDao;
    private PrestataireDao prestataireDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private RatingBar rbNote;
    private EditText etCommentaire;
    private Button btnNoter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_avis);

        reservationId = getIntent().getLongExtra(IntentKeys.EXTRA_RESERVATION_ID, -1L);
        providerId = getIntent().getLongExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, -1L);
        clientId = Long.parseLong(SessionManager.getId(this));

        if (reservationId == -1L || providerId == -1L) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        dbHelper = new KhadmaDbHelper(this);
        avisDao = new AvisDao(dbHelper);
        prestataireDao = new PrestataireDao(dbHelper);

        Toolbar toolbar = findViewById(R.id.toolbar);
        rbNote = findViewById(R.id.rb_note);
        etCommentaire = findViewById(R.id.et_commentaire);
        btnNoter = findViewById(R.id.btn_noter);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_avis);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        TextView tvInfo = findViewById(R.id.tv_avis_prestataire_info);
        String providerName = getIntent().getStringExtra(IntentKeys.EXTRA_UTILISATEUR_NOM);
        tvInfo.setText(providerName != null ? providerName : getString(R.string.detail_introuvable));

        String[] from = {
                KhadmaContract.COL_NOM + " AS nom_client",
                KhadmaContract.COL_NOTE,
                KhadmaContract.COL_COMMENTAIRE,
                KhadmaContract.COL_DATE_AVIS
        };
        int[] to = {
                R.id.tv_avis_client,
                R.id.tv_avis_note,
                R.id.tv_avis_commentaire,
                R.id.tv_avis_date
        };

        adapter = new SimpleCursorAdapter(this, R.layout.item_avis, null, from, to, 0);
        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                if (view.getId() == R.id.tv_avis_note) {
                    int note = cursor.getInt(cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOTE));
                    ((TextView) view).setText(getString(R.string.item_avis_note_format, (float) note));
                    return true;
                }
                if (view.getId() == R.id.tv_avis_date) {
                    String date = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_DATE_AVIS));
                    ((TextView) view).setText(date);
                    return true;
                }
                return false;
            }
        });

        ListView liste = findViewById(R.id.liste_avis);
        liste.setAdapter(adapter);

        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmerSuppressionAvis(id);
            return true;
        });

        btnNoter.setOnClickListener(v -> deposerAvis());

        chargerAvis();
    }

    @Override
    protected void onResume() {
        super.onResume();
        chargerAvis();
    }

    private void chargerAvis() {
        findViewById(R.id.progress_avis).setVisibility(View.VISIBLE);
        findViewById(R.id.liste_avis).setVisibility(View.GONE);
        findViewById(R.id.layout_avis_vide).setVisibility(View.GONE);
        findViewById(R.id.layout_avis_erreur).setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = avisDao.listerParPrestataire(providerId);
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    if (curseur.getCount() == 0) {
                        findViewById(R.id.liste_avis).setVisibility(View.GONE);
                        findViewById(R.id.layout_avis_vide).setVisibility(View.VISIBLE);
                    } else {
                        findViewById(R.id.liste_avis).setVisibility(View.VISIBLE);
                        findViewById(R.id.layout_avis_vide).setVisibility(View.GONE);
                    }
                    findViewById(R.id.progress_avis).setVisibility(View.GONE);
                    findViewById(R.id.layout_avis_erreur).setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement avis", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_avis).setVisibility(View.GONE);
                    findViewById(R.id.liste_avis).setVisibility(View.GONE);
                    findViewById(R.id.layout_avis_vide).setVisibility(View.GONE);
                    findViewById(R.id.layout_avis_erreur).setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void deposerAvis() {
        float noteFloat = rbNote.getRating();
        int note = Math.round(noteFloat);
        String commentaire = etCommentaire.getText().toString().trim();

        if (note < 1 || note > 5) {
            Toast.makeText(this, R.string.error_note_invalide, Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(commentaire)) {
            etCommentaire.setError(getString(R.string.error_message_requis));
            etCommentaire.requestFocus();
            return;
        }

        new Thread(() -> {
            try {
                long resultat = avisDao.ajouter(reservationId, clientId, providerId, note, commentaire);
                if (resultat != -1L) {
                    double noteMoyenne = avisDao.calculerNoteMoyenne(providerId);
                    int nombreAvis = avisDao.compterParPrestataire(providerId);
                    prestataireDao.modifierNoteMoyenne(providerId, noteMoyenne, nombreAvis);

                    runOnUiThread(() -> {
                        etCommentaire.setText(null);
                        rbNote.setRating(0);
                        Toast.makeText(this, R.string.msg_avis_depose, Toast.LENGTH_SHORT).show();
                        chargerAvis();
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec depot avis", e);
                runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void confirmerSuppressionAvis(final long avisId) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_supprimer_avis_titre)
                .setMessage(R.string.dialog_supprimer_avis_message)
                .setPositiveButton(R.string.btn_deconnecter, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            int lignes = avisDao.supprimer(avisId);
                            if (lignes > 0) {
                                double noteMoyenne = avisDao.calculerNoteMoyenne(providerId);
                                int nombreAvis = avisDao.compterParPrestataire(providerId);
                                prestataireDao.modifierNoteMoyenne(providerId, noteMoyenne, nombreAvis);
                                runOnUiThread(() -> chargerAvis());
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
