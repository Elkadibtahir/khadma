package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class AvisDao {

    private static final String REQUETE_SELECTION =
            "SELECT a." + KhadmaContract.COL_ID + " AS _id, "
                    + "a." + KhadmaContract.COL_RESERVATION_ID + ", "
                    + "a." + KhadmaContract.COL_CLIENT_ID + ", "
                    + "a." + KhadmaContract.COL_PRESTATAIRE_ID + ", "
                    + "a." + KhadmaContract.COL_NOTE + ", "
                    + "a." + KhadmaContract.COL_COMMENTAIRE + ", "
                    + "a." + KhadmaContract.COL_DATE_AVIS + ", "
                    + "u." + KhadmaContract.COL_NOM + " AS nom_client "
                    + "FROM " + KhadmaContract.TABLE_AVIS + " a "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u "
                    + "ON u." + KhadmaContract.COL_ID + " = a." + KhadmaContract.COL_CLIENT_ID;

    private static final String ORDRE_PAR_DEFAUT =
            " ORDER BY a." + KhadmaContract.COL_DATE_AVIS + " DESC, "
                    + "a." + KhadmaContract.COL_ID + " DESC";

    private final KhadmaDbHelper dbHelper;

    public AvisDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long ajouter(long reservationId, long clientId, long prestataireId, int note, String commentaire) {
        verifierNote(note);
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_RESERVATION_ID, reservationId);
        values.put(KhadmaContract.COL_CLIENT_ID, clientId);
        values.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
        values.put(KhadmaContract.COL_NOTE, note);
        values.put(KhadmaContract.COL_COMMENTAIRE, commentaire);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_AVIS, null, values);
    }

    public Cursor lister() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    public Cursor listerParPrestataire(long prestataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE a." + KhadmaContract.COL_PRESTATAIRE_ID + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(prestataireId)});
    }

    public Cursor listerParClient(long clientId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE a." + KhadmaContract.COL_CLIENT_ID + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(clientId)});
    }

    public Cursor trouverParId(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE a." + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public Cursor trouverParReservation(long reservationId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE a." + KhadmaContract.COL_RESERVATION_ID + " = ?",
                new String[]{String.valueOf(reservationId)});
    }

    public int modifier(long id, int note, String commentaire) {
        verifierNote(note);
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOTE, note);
        values.put(KhadmaContract.COL_COMMENTAIRE, commentaire);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_AVIS,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public double calculerNoteMoyenne(long prestataireId) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT AVG(" + KhadmaContract.COL_NOTE + ") FROM " + KhadmaContract.TABLE_AVIS
                        + " WHERE " + KhadmaContract.COL_PRESTATAIRE_ID + " = ?",
                new String[]{String.valueOf(prestataireId)});
        try {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getDouble(0);
            }
            return 0.0;
        } finally {
            cursor.close();
        }
    }

    public int compterParPrestataire(long prestataireId) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_AVIS
                        + " WHERE " + KhadmaContract.COL_PRESTATAIRE_ID + " = ?",
                new String[]{String.valueOf(prestataireId)});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int supprimer(long id) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_AVIS,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public double calculerNoteMoyenneGlobaleAvecDate(String dateDebut, String dateFin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT AVG(" + KhadmaContract.COL_NOTE + ") FROM " + KhadmaContract.TABLE_AVIS
                        + " WHERE date(" + KhadmaContract.COL_DATE_AVIS + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_DATE_AVIS + ") <= date(?)",
                new String[]{dateDebut, dateFin});
        try {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getDouble(0);
            }
            return 0.0;
        } finally {
            cursor.close();
        }
    }

    public int compterAvisAvecDate(String dateDebut, String dateFin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_AVIS
                        + " WHERE date(" + KhadmaContract.COL_DATE_AVIS + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_DATE_AVIS + ") <= date(?)",
                new String[]{dateDebut, dateFin});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public Cursor listerAvecLimite(int limite) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + ORDRE_PAR_DEFAUT + " LIMIT ?",
                new String[]{String.valueOf(limite)});
    }

    public int[] repartitionNotesAvecDate(String dateDebut, String dateFin) {
        int[] repartition = new int[5];
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT " + KhadmaContract.COL_NOTE + ", COUNT(*) FROM " + KhadmaContract.TABLE_AVIS
                        + " WHERE date(" + KhadmaContract.COL_DATE_AVIS + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_DATE_AVIS + ") <= date(?)"
                        + " GROUP BY " + KhadmaContract.COL_NOTE,
                new String[]{dateDebut, dateFin});
        try {
            while (cursor.moveToNext()) {
                int note = cursor.getInt(0);
                if (note >= 1 && note <= 5) {
                    repartition[note - 1] = cursor.getInt(1);
                }
            }
        } finally {
            cursor.close();
        }
        return repartition;
    }

    private static void verifierNote(int note) {
        if (note < 1 || note > 5) {
            throw new IllegalArgumentException("La note doit etre comprise entre 1 et 5");
        }
    }
}
