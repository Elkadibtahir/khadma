package com.example.khadma.ui;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RatingBar;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.khadma.R;
import com.example.khadma.data.AvisDao;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.util.Formats;
import com.example.khadma.util.IntentKeys;
import com.example.khadma.util.Validation;

/**
 * Avis d'un prestataire. Le formulaire n'apparaît que si l'écran est ouvert depuis une
 * réservation (EXTRA_RESERVATION_ID) ; chacun ne modifie que ses propres avis.
 */
public class AvisActivity extends BaseActivity {

    private long reservationId;
    private long prestataireId;
    private AvisDao avisDao;
    private SimpleCursorAdapter adapter;
    private ListView liste;
    private RatingBar rbNote;
    private EditText etCommentaire;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_avis);
        if (!exigerRole()) {
            return;
        }
        configurerBarre(R.string.title_avis, true);
        reservationId = getIntent().getLongExtra(IntentKeys.EXTRA_RESERVATION_ID, -1L);
        prestataireId = getIntent().getLongExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, -1L);
        Prestataire p = new PrestataireDao(dbHelper).getProviderById(prestataireId);
        if (p == null) {
            toast(R.string.detail_introuvable);
            finish();
            return;
        }
        ((TextView) findViewById(R.id.tv_avis_prestataire_info)).setText(p.getNom());

        avisDao = new AvisDao(dbHelper);
        rbNote = findViewById(R.id.rb_note);
        etCommentaire = findViewById(R.id.et_commentaire);
        findViewById(R.id.layout_avis_formulaire)
                .setVisibility(reservationId == -1L ? View.GONE : View.VISIBLE);

        adapter = new SimpleCursorAdapter(this, R.layout.item_avis, null,
                new String[]{"nom_client", KhadmaContract.COL_NOTE,
                        KhadmaContract.COL_COMMENTAIRE, KhadmaContract.COL_DATE_AVIS},
                new int[]{R.id.tv_avis_client, R.id.tv_avis_note,
                        R.id.tv_avis_commentaire, R.id.tv_avis_date}, 0);
        adapter.setViewBinder((view, c, column) -> {
            if (view.getId() == R.id.tv_avis_note) {
                ((TextView) view).setText(getString(R.string.item_avis_note_format, (float) c.getInt(column)));
                return true;
            }
            if (view.getId() == R.id.tv_avis_date) {
                ((TextView) view).setText(Formats.date(c.getString(column)));
                return true;
            }
            return false;
        });
        liste = findViewById(R.id.liste_avis);
        liste.setAdapter(adapter);
        liste.setOnItemLongClickListener((parent, view, position, id) -> {
            Cursor c = (Cursor) adapter.getItem(position);
            if (c.getLong(c.getColumnIndexOrThrow(KhadmaContract.COL_CLIENT_ID)) == utilisateur.getId()) {
                choisirAction(id,
                        c.getInt(c.getColumnIndexOrThrow(KhadmaContract.COL_NOTE)),
                        c.getString(c.getColumnIndexOrThrow(KhadmaContract.COL_COMMENTAIRE)));
            } else {
                toast(R.string.error_avis_autrui);
            }
            return true;
        });
        findViewById(R.id.btn_noter).setOnClickListener(v -> deposer());
        findViewById(R.id.btn_avis_reessayer).setOnClickListener(v -> actualiserListe());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            actualiserListe();
        }
    }

    private void actualiserListe() {
        View erreur = findViewById(R.id.layout_avis_erreur);
        erreur.setVisibility(View.GONE);
        executer(findViewById(R.id.progress_avis),
                () -> avisDao.getReviewsByProvider(prestataireId),
                curseur -> {
                    adapter.changeCursor(curseur);
                    afficherListe(liste, findViewById(R.id.layout_avis_vide), curseur.getCount());
                },
                e -> erreur.setVisibility(View.VISIBLE));
    }

    private void deposer() {
        float note = rbNote.getRating();
        String commentaire = etCommentaire.getText().toString().trim();
        if (!Validation.noteValide(note)) {
            toast(R.string.error_note_invalide);
            return;
        }
        if (commentaire.isEmpty()) {
            etCommentaire.setError(getString(R.string.khadma_error_champ_requis));
            etCommentaire.requestFocus();
            return;
        }
        executer(findViewById(R.id.progress_avis),
                () -> avisDao.addReview(reservationId, utilisateur.getId(), prestataireId, note, commentaire),
                id -> {
                    if (id == -1L) {
                        toast(R.string.error_avis_impossible);
                        return;
                    }
                    etCommentaire.setText(null);
                    rbNote.setRating(0);
                    toast(R.string.msg_avis_depose);
                    actualiserListe();
                });
    }

    private void choisirAction(long avisId, int note, String commentaire) {
        String[] actions = {getString(R.string.admin_action_modifier),
                getString(R.string.admin_action_supprimer)};
        new AlertDialog.Builder(this)
                .setItems(actions, (d, choix) -> {
                    if (choix == 0) {
                        modifier(avisId, note, commentaire);
                    } else {
                        supprimer(avisId);
                    }
                })
                .show();
    }

    private void modifier(long avisId, int note, String commentaire) {
        String[] notes = {"1 ★", "2 ★", "3 ★", "4 ★", "5 ★"};
        int[] choisie = {note};
        new AlertDialog.Builder(this)
                .setTitle(R.string.label_note)
                .setSingleChoiceItems(notes, note - 1, (d, i) -> choisie[0] = i + 1)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    EditText champ = new EditText(this);
                    champ.setText(commentaire);
                    new AlertDialog.Builder(this)
                            .setTitle(R.string.label_commentaire)
                            .setView(champ)
                            .setPositiveButton(R.string.btn_enregistrer, (d2, w2) -> {
                                String texte = champ.getText().toString().trim();
                                executer(findViewById(R.id.progress_avis),
                                        () -> avisDao.updateReview(avisId, choisie[0], texte),
                                        lignes -> actualiserListe());
                            })
                            .setNegativeButton(R.string.btn_annuler, null)
                            .show();
                })
                .setNegativeButton(R.string.btn_annuler, null)
                .show();
    }

    private void supprimer(long avisId) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_supprimer_avis_titre)
                .setMessage(R.string.dialog_supprimer_avis_message)
                .setPositiveButton(R.string.admin_action_supprimer, (d, w) ->
                        executer(findViewById(R.id.progress_avis),
                                () -> avisDao.deleteReview(avisId),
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
