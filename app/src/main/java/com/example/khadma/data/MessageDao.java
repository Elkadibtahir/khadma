package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class MessageDao {

    private static final String REQUETE_SELECTION =
            "SELECT m." + KhadmaContract.COL_ID + " AS _id, "
                    + "m." + KhadmaContract.COL_EXPEDITEUR_ID + ", "
                    + "m." + KhadmaContract.COL_DESTINATAIRE_ID + ", "
                    + "m." + KhadmaContract.COL_RESERVATION_ID + ", "
                    + "m." + KhadmaContract.COL_CONTENU + ", "
                    + "m." + KhadmaContract.COL_ENVOYE_LE + ", "
                    + "m." + KhadmaContract.COL_LU + ", "
                    + "e." + KhadmaContract.COL_NOM + " AS nom_expediteur, "
                    + "d." + KhadmaContract.COL_NOM + " AS nom_destinataire "
                    + "FROM " + KhadmaContract.TABLE_MESSAGES + " m "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " e "
                    + "ON e." + KhadmaContract.COL_ID + " = m." + KhadmaContract.COL_EXPEDITEUR_ID + " "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " d "
                    + "ON d." + KhadmaContract.COL_ID + " = m." + KhadmaContract.COL_DESTINATAIRE_ID;

    private static final String ORDRE_CHRONOLOGIQUE =
            " ORDER BY m." + KhadmaContract.COL_ENVOYE_LE + " ASC, "
                    + "m." + KhadmaContract.COL_ID + " ASC";

    private static final String ORDRE_PLUS_RECENT =
            " ORDER BY m." + KhadmaContract.COL_ENVOYE_LE + " DESC, "
                    + "m." + KhadmaContract.COL_ID + " DESC";

    private final KhadmaDbHelper dbHelper;

    public MessageDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long ajouter(long expediteurId, long destinataireId, Long reservationId, String contenu) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_EXPEDITEUR_ID, expediteurId);
        values.put(KhadmaContract.COL_DESTINATAIRE_ID, destinataireId);
        if (reservationId == null) {
            values.putNull(KhadmaContract.COL_RESERVATION_ID);
        } else {
            values.put(KhadmaContract.COL_RESERVATION_ID, reservationId);
        }
        values.put(KhadmaContract.COL_CONTENU, contenu);
        values.put(KhadmaContract.COL_LU, 0);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_MESSAGES, null, values);
    }

    public Cursor lister() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PLUS_RECENT, null);
    }

    public Cursor listerConversation(long utilisateurA, long utilisateurB) {
        String selection = " WHERE ((m." + KhadmaContract.COL_EXPEDITEUR_ID + " = ?"
                + " AND m." + KhadmaContract.COL_DESTINATAIRE_ID + " = ?)"
                + " OR (m." + KhadmaContract.COL_EXPEDITEUR_ID + " = ?"
                + " AND m." + KhadmaContract.COL_DESTINATAIRE_ID + " = ?))";
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + selection + ORDRE_CHRONOLOGIQUE,
                new String[]{
                        String.valueOf(utilisateurA), String.valueOf(utilisateurB),
                        String.valueOf(utilisateurB), String.valueOf(utilisateurA)
                });
    }

    public Cursor listerParDestinataire(long destinataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE m." + KhadmaContract.COL_DESTINATAIRE_ID + " = ?"
                        + ORDRE_PLUS_RECENT,
                new String[]{String.valueOf(destinataireId)});
    }

    public Cursor listerParExpediteur(long expediteurId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE m." + KhadmaContract.COL_EXPEDITEUR_ID + " = ?"
                        + ORDRE_PLUS_RECENT,
                new String[]{String.valueOf(expediteurId)});
    }

    public Cursor listerNonLus(long destinataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE m." + KhadmaContract.COL_DESTINATAIRE_ID + " = ?"
                        + " AND m." + KhadmaContract.COL_LU + " = ?" + ORDRE_PLUS_RECENT,
                new String[]{String.valueOf(destinataireId), "0"});
    }

    public Cursor listerParReservation(long reservationId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE m." + KhadmaContract.COL_RESERVATION_ID + " = ?"
                        + ORDRE_CHRONOLOGIQUE,
                new String[]{String.valueOf(reservationId)});
    }

    public Cursor trouverParId(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE m." + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifier(long id, String contenu) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_CONTENU, contenu);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_MESSAGES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int marquerCommeLu(long id) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_LU, 1);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_MESSAGES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int marquerConversationCommeLue(long destinataireId, long expediteurId) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_LU, 1);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_MESSAGES,
                values,
                KhadmaContract.COL_DESTINATAIRE_ID + " = ? AND "
                        + KhadmaContract.COL_EXPEDITEUR_ID + " = ? AND "
                        + KhadmaContract.COL_LU + " = ?",
                new String[]{String.valueOf(destinataireId), String.valueOf(expediteurId), "0"});
    }

    public int compterNonLus(long destinataireId) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_MESSAGES
                        + " WHERE " + KhadmaContract.COL_DESTINATAIRE_ID + " = ?"
                        + " AND " + KhadmaContract.COL_LU + " = ?",
                new String[]{String.valueOf(destinataireId), "0"});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int supprimer(long id) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_MESSAGES,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int compterTousAvecDate(String dateDebut, String dateFin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_MESSAGES
                        + " WHERE date(" + KhadmaContract.COL_ENVOYE_LE + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_ENVOYE_LE + ") <= date(?)",
                new String[]{dateDebut, dateFin});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }
}
