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
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.MessageDao;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.SessionManager;

public class MessagerieActivity extends AppCompatActivity {

    private static final String TAG = "MessagerieActivity";

    private long reservationId;
    private long providerId;
    private long destinataireId;
    private long clientId;

    private KhadmaDbHelper dbHelper;
    private MessageDao messageDao;
    private SimpleCursorAdapter adapter;
    private Cursor curseurActuel;

    private EditText etMessage;
    private Button btnEnvoyer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_messagerie);

        reservationId = getIntent().getLongExtra(IntentKeys.EXTRA_RESERVATION_ID, -1L);
        providerId = getIntent().getLongExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, -1L);
        clientId = Long.parseLong(SessionManager.getId(this));

        if (reservationId == -1L || providerId == -1L) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        dbHelper = new KhadmaDbHelper(this);
        messageDao = new MessageDao(dbHelper);

        Cursor curseurPrestataire = new PrestataireDao(dbHelper).trouverParId(providerId);
        try {
            if (curseurPrestataire.moveToFirst()) {
                destinataireId = curseurPrestataire.getLong(
                        curseurPrestataire.getColumnIndexOrThrow(KhadmaContract.COL_UTILISATEUR_ID));
            }
        } finally {
            curseurPrestataire.close();
        }
        if (destinataireId <= 0L) {
            Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        etMessage = findViewById(R.id.et_message);
        btnEnvoyer = findViewById(R.id.btn_envoyer_message);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_messagerie);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        String[] from = {
                "nom_expediteur",
                KhadmaContract.COL_CONTENU,
                KhadmaContract.COL_ENVOYE_LE,
                KhadmaContract.COL_LU
        };
        int[] to = {
                R.id.tv_message_expediteur,
                R.id.tv_message_contenu,
                R.id.tv_message_date,
                R.id.tv_message_statut
        };

        adapter = new SimpleCursorAdapter(this, R.layout.item_message, null, from, to, 0);
        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                if (view.getId() == R.id.tv_message_date) {
                    String date = cursor.getString(cursor.getColumnIndexOrThrow(KhadmaContract.COL_ENVOYE_LE));
                    ((TextView) view).setText(date);
                    return true;
                }
                if (view.getId() == R.id.tv_message_statut) {
                    int lu = cursor.getInt(cursor.getColumnIndexOrThrow(KhadmaContract.COL_LU));
                    ((TextView) view).setText(lu == 1 ? R.string.item_message_lu : R.string.item_message_non_lu);
                    return true;
                }
                return false;
            }
        });

        ListView liste = findViewById(R.id.liste_messages);
        liste.setAdapter(adapter);

        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmerSuppressionMessage(id);
            return true;
        });

        btnEnvoyer.setOnClickListener(v -> envoyerMessage());

        chargerMessages();
    }

    @Override
    protected void onResume() {
        super.onResume();
        chargerMessages();
    }

    private void chargerMessages() {
        findViewById(R.id.progress_messagerie).setVisibility(View.VISIBLE);
        findViewById(R.id.liste_messages).setVisibility(View.GONE);
        findViewById(R.id.layout_messagerie_vide).setVisibility(View.GONE);
        findViewById(R.id.layout_messagerie_erreur).setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Cursor curseur = messageDao.listerParReservation(reservationId);
                runOnUiThread(() -> {
                    if (curseurActuel != null) {
                        curseurActuel.close();
                    }
                    curseurActuel = curseur;
                    adapter.swapCursor(curseur);
                    if (curseur.getCount() == 0) {
                        findViewById(R.id.liste_messages).setVisibility(View.GONE);
                        findViewById(R.id.layout_messagerie_vide).setVisibility(View.VISIBLE);
                    } else {
                        findViewById(R.id.liste_messages).setVisibility(View.VISIBLE);
                        findViewById(R.id.layout_messagerie_vide).setVisibility(View.GONE);
                    }
                    findViewById(R.id.progress_messagerie).setVisibility(View.GONE);
                    findViewById(R.id.layout_messagerie_erreur).setVisibility(View.GONE);
                });
            } catch (Exception e) {
                Log.e(TAG, "Echec chargement messages", e);
                runOnUiThread(() -> {
                    findViewById(R.id.progress_messagerie).setVisibility(View.GONE);
                    findViewById(R.id.liste_messages).setVisibility(View.GONE);
                    findViewById(R.id.layout_messagerie_vide).setVisibility(View.GONE);
                    findViewById(R.id.layout_messagerie_erreur).setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    private void envoyerMessage() {
        String contenu = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(contenu)) {
            etMessage.setError(getString(R.string.error_message_requis));
            etMessage.requestFocus();
            return;
        }

        new Thread(() -> {
            try {
                long resultat = messageDao.ajouter(clientId, destinataireId, reservationId, contenu);
                if (resultat != -1L) {
                    runOnUiThread(() -> {
                        etMessage.setText(null);
                        Toast.makeText(this, R.string.msg_message_envoye, Toast.LENGTH_SHORT).show();
                        chargerMessages();
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e(TAG, "Echec envoi message", e);
                runOnUiThread(() -> Toast.makeText(this, R.string.error_creation_compte_impossible, Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void confirmerSuppressionMessage(final long messageId) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_supprimer_message_titre)
                .setMessage(R.string.dialog_supprimer_message_message)
                .setPositiveButton(R.string.btn_deconnecter, (dialog, which) -> {
                    new Thread(() -> {
                        try {
                            int lignes = messageDao.supprimer(messageId);
                            if (lignes > 0) {
                                runOnUiThread(() -> chargerMessages());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Echec suppression message", e);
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
