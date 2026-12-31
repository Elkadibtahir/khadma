package com.example.khadma.ui.admin;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.AvisDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.MessageDao;

/** Modération des avis et des messages, un bouton basculant d'une liste à l'autre. */
public class AdminModerationActivity extends AdminListeActivity {

    private static final String STATE_MESSAGES = "state_messages";

    private AvisDao avisDao;
    private MessageDao messageDao;
    private volatile boolean messages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!initialiser(savedInstanceState, R.layout.activity_admin_moderation,
                R.string.admin_action_moderation, R.id.liste_admin_moderation,
                R.id.layout_admin_moderation_vide, R.id.layout_admin_moderation_erreur,
                R.id.progress_admin_moderation, R.id.btn_admin_moderation_reessayer)) {
            return;
        }
        avisDao = new AvisDao(dbHelper);
        messageDao = new MessageDao(dbHelper);
        messages = savedInstanceState != null && savedInstanceState.getBoolean(STATE_MESSAGES);

        Button bascule = findViewById(R.id.btn_admin_moderation_bascule);
        bascule.setOnClickListener(v -> {
            messages = !messages;
            installerAdaptateur(bascule);
            actualiserListe();
        });
        installerAdaptateur(bascule);
        liste.setOnItemClickListener((parent, view, position, id) -> ouvrirMenu(view, id));
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            ouvrirMenu(view, id);
            return true;
        });
    }

    /** Les deux listes partagent la même ligne : auteur, information, texte, destinataire. */
    private void installerAdaptateur(Button bascule) {
        if (adapter != null) {
            adapter.changeCursor(null);
        }
        bascule.setText(messages ? R.string.admin_voir_avis : R.string.admin_voir_messages);
        String[] colonnes = messages
                ? new String[]{"nom_expediteur", KhadmaContract.COL_ENVOYE_LE,
                KhadmaContract.COL_CONTENU, "nom_destinataire"}
                : new String[]{"nom_client", KhadmaContract.COL_NOTE,
                KhadmaContract.COL_COMMENTAIRE, "nom_prestataire"};
        adapter = new SimpleCursorAdapter(this, R.layout.item_admin_avis, null, colonnes,
                new int[]{R.id.tv_admin_avis_client, R.id.tv_admin_avis_note,
                        R.id.tv_admin_avis_commentaire, R.id.tv_admin_avis_prestataire}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (!messages && view.getId() == R.id.tv_admin_avis_note) {
                ((TextView) view).setText(getString(R.string.item_avis_note_format, (float) c.getInt(column)));
                return true;
            }
            return false;
        });
        liste.setAdapter(adapter);
    }

    @Override
    protected Cursor requete() {
        return messages ? messageDao.getAllMessages() : avisDao.getAllReviews();
    }

    private void ouvrirMenu(View view, long id) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add(R.string.admin_action_supprimer);
        popup.setOnMenuItemClickListener(item -> {
            confirmerSuppression(id, messages);
            return true;
        });
        popup.show();
    }

    private void confirmerSuppression(long id, boolean message) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.admin_dialog_confirmer_suppression_titre)
                .setMessage(R.string.admin_dialog_confirmer_suppression_message)
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) -> modifier(() -> {
                    int lignes = message ? messageDao.deleteMessage(id) : avisDao.deleteReview(id);
                    if (lignes != 1) {
                        return false;
                    }
                    journaliser("SUPPRESSION", message ? "MESSAGE" : "AVIS", id, null);
                    return true;
                }, R.string.admin_msg_element_supprime, R.string.error_operation))
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_MESSAGES, messages);
    }
}
