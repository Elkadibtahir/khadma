package com.example.khadma.ui;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.MessageDao;
import com.example.khadma.data.ReservationDao;
import com.example.khadma.modele.Reservation;
import com.example.khadma.util.IntentKeys;

public class MessagerieActivity extends BaseActivity {

    private long reservationId;
    private long destinataireId;
    private MessageDao messageDao;
    private SimpleCursorAdapter adapter;
    private ListView liste;
    private EditText etMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messagerie);
        if (!exigerRole(KhadmaContract.ROLE_CLIENT, KhadmaContract.ROLE_PRESTATAIRE)) {
            return;
        }
        reservationId = getIntent().getLongExtra(IntentKeys.EXTRA_RESERVATION_ID, -1L);
        Reservation r = new ReservationDao(dbHelper).getBookingById(reservationId);
        // Seules les deux parties de la réservation accèdent à la conversation.
        if (r == null || (r.clientId != utilisateur.getId()
                && r.utilisateurPrestataireId != utilisateur.getId())) {
            toast(R.string.acces_refuse);
            finish();
            return;
        }
        boolean client = r.clientId == utilisateur.getId();
        destinataireId = client ? r.utilisateurPrestataireId : r.clientId;
        configurerBarre(R.string.title_messagerie, true);
        ((TextView) findViewById(R.id.tv_messagerie_info))
                .setText(client ? r.nomPrestataire : r.nomClient);

        messageDao = new MessageDao(dbHelper);
        etMessage = findViewById(R.id.et_message);
        adapter = new SimpleCursorAdapter(this, R.layout.item_message, null,
                new String[]{"nom_expediteur", KhadmaContract.COL_CONTENU,
                        KhadmaContract.COL_ENVOYE_LE, KhadmaContract.COL_LU},
                new int[]{R.id.tv_message_expediteur, R.id.tv_message_contenu,
                        R.id.tv_message_date, R.id.tv_message_statut}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (view.getId() == R.id.tv_message_statut) {
                ((TextView) view).setText(c.getInt(column) == 1
                        ? R.string.item_message_lu : R.string.item_message_non_lu);
                return true;
            }
            return false;
        });
        liste = findViewById(R.id.liste_messages);
        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            Cursor c = (Cursor) adapter.getItem(position);
            if (c.getLong(c.getColumnIndexOrThrow(KhadmaContract.COL_EXPEDITEUR_ID))
                    == utilisateur.getId()) {
                choisirAction(id, c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_CONTENU)));
            } else {
                toast(R.string.error_message_autrui);
            }
            return true;
        });
        findViewById(R.id.btn_envoyer_message).setOnClickListener(v -> envoyer());
        findViewById(R.id.btn_messagerie_reessayer).setOnClickListener(v -> actualiserListe());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            actualiserListe();
        }
    }

    private void actualiserListe() {
        View erreur = findViewById(R.id.layout_messagerie_erreur);
        erreur.setVisibility(View.GONE);
        executer(findViewById(R.id.progress_messagerie),
                () -> {
                    messageDao.markBookingMessagesRead(reservationId, utilisateur.getId());
                    return messageDao.getMessagesByBooking(reservationId);
                },
                curseur -> {
                    adapter.changeCursor(curseur);
                    afficherListe(liste, findViewById(R.id.layout_messagerie_vide), curseur.getCount());
                    liste.setSelection(curseur.getCount() - 1);
                },
                e -> erreur.setVisibility(View.VISIBLE));
    }

    private void envoyer() {
        String contenu = etMessage.getText().toString().trim();
        if (contenu.isEmpty()) {
            etMessage.setError(getString(R.string.error_message_requis));
            etMessage.requestFocus();
            return;
        }
        executer(findViewById(R.id.progress_messagerie),
                () -> messageDao.sendMessage(reservationId, utilisateur.getId(), destinataireId, contenu),
                id -> {
                    if (id == -1L) {
                        toast(R.string.error_operation);
                        return;
                    }
                    etMessage.setText(null);
                    actualiserListe();
                });
    }

    private void choisirAction(long messageId, String contenu) {
        String[] actions = {getString(R.string.admin_action_modifier),
                getString(R.string.admin_action_supprimer)};
        new AlertDialog.Builder(this)
                .setItems(actions, (d, choix) -> {
                    if (choix == 0) {
                        modifier(messageId, contenu);
                    } else {
                        supprimer(messageId);
                    }
                })
                .show();
    }

    private void modifier(long messageId, String contenu) {
        EditText champ = new EditText(this);
        champ.setText(contenu);
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_action_modifier)
                .setView(champ)
                .setPositiveButton(R.string.btn_enregistrer, (d, w) -> {
                    String texte = champ.getText().toString().trim();
                    executer(findViewById(R.id.progress_messagerie),
                            () -> messageDao.updateMessageContent(messageId, texte),
                            lignes -> actualiserListe());
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void supprimer(long messageId) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_supprimer_message_titre)
                .setMessage(R.string.dialog_supprimer_message_message)
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) ->
                        executer(findViewById(R.id.progress_messagerie),
                                () -> messageDao.deleteMessage(messageId),
                                lignes -> actualiserListe()))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) {
            adapter.changeCursor(null);
        }
        super.onDestroy();
    }
}
