package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.khadma.util.Validation;

public class AvisDao {

    private static final String REQUETE_SELECTION =
            "SELECT a.id AS _id, a.reservation_id, a.client_id, a.prestataire_id, a.note, "
                    + "a.commentaire, date(a.date_avis, 'localtime') AS date_avis, u.nom AS nom_client, "
                    + "pu.nom AS nom_prestataire "
                    + "FROM " + KhadmaContract.TABLE_AVIS + " a "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u ON u.id = a.client_id "
                    + "INNER JOIN " + KhadmaContract.TABLE_PRESTATAIRES + " p ON p.id = a.prestataire_id "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " pu ON pu.id = p.utilisateur_id";

    private static final String ORDRE_PAR_DEFAUT = " ORDER BY a.date_avis DESC, a.id DESC";

    private final KhadmaDbHelper dbHelper;

    public AvisDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Un avis par réservation TERMINEE appartenant au client. Retourne -1 sinon.
     * La moyenne du prestataire est recalculée dans la même transaction.
     */
    public long addReview(long reservationId, long clientId, long prestataireId, float note,
                          String commentaire) {
        if (!Validation.noteValide(note)) {
            return -1L;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (!Sql.existe(db, "SELECT 1 FROM " + KhadmaContract.TABLE_RESERVATIONS
                            + " WHERE id = ? AND client_id = ? AND prestataire_id = ? AND statut = ?",
                    reservationId, clientId, prestataireId, KhadmaContract.STATUT_TERMINEE)
                    || Sql.existe(db, "SELECT 1 FROM " + KhadmaContract.TABLE_AVIS
                    + " WHERE reservation_id = ?", reservationId)) {
                return -1L;
            }
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_RESERVATION_ID, reservationId);
            values.put(KhadmaContract.COL_CLIENT_ID, clientId);
            values.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
            values.put(KhadmaContract.COL_NOTE, Math.round(note));
            values.put(KhadmaContract.COL_COMMENTAIRE, commentaire);
            long id = db.insert(KhadmaContract.TABLE_AVIS, null, values);
            recalculer(db, prestataireId);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public Cursor getReviewsByProvider(long prestataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE a.prestataire_id = ?" + ORDRE_PAR_DEFAUT,
                Sql.texte(prestataireId));
    }

    public Cursor getAllReviews() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    public int updateReview(long avisId, float note, String commentaire) {
        if (!Validation.noteValide(note)) {
            return 0;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_NOTE, Math.round(note));
            values.put(KhadmaContract.COL_COMMENTAIRE, commentaire);
            long prestataireId = prestataireDe(db, avisId);
            int lignes = Sql.modifier(db, KhadmaContract.TABLE_AVIS, avisId, values);
            recalculer(db, prestataireId);
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    public int deleteReview(long avisId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            long prestataireId = prestataireDe(db, avisId);
            int lignes = db.delete(KhadmaContract.TABLE_AVIS, "id = ?", Sql.texte(avisId));
            recalculer(db, prestataireId);
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    public double getAverageRating(long debut, long fin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT AVG(note) FROM " + KhadmaContract.TABLE_AVIS
                        + " WHERE " + Sql.entre(KhadmaContract.COL_DATE_AVIS), Sql.texte(debut, fin));
        try {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0.0;
        } finally {
            cursor.close();
        }
    }

    /** Nombre d'avis par note, de 1 (index 0) à 5 (index 4). */
    public int[] getRatingDistribution(long debut, long fin) {
        int[] repartition = new int[5];
        for (int note = 1; note <= 5; note++) {
            repartition[note - 1] = (int) Sql.entier(dbHelper.getReadableDatabase(),
                    "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_AVIS + " WHERE note = "
                            + note + " AND " + Sql.entre(KhadmaContract.COL_DATE_AVIS), debut, fin);
        }
        return repartition;
    }

    static void recalculer(SQLiteDatabase db, long prestataireId) {
        db.execSQL("UPDATE " + KhadmaContract.TABLE_PRESTATAIRES + " SET "
                        + "note_moyenne = COALESCE((SELECT AVG(note) FROM avis WHERE prestataire_id = ?), 0), "
                        + "nombre_avis = (SELECT COUNT(*) FROM avis WHERE prestataire_id = ?) "
                        + "WHERE id = ?",
                new Object[]{prestataireId, prestataireId, prestataireId});
    }

    private static long prestataireDe(SQLiteDatabase db, long avisId) {
        return Sql.entier(db, "SELECT prestataire_id FROM " + KhadmaContract.TABLE_AVIS
                + " WHERE id = ?", avisId);
    }
}
