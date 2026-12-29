package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class DisponibiliteDao {

    private static final String REQUETE_SELECTION =
            "SELECT " + KhadmaContract.COL_ID + " AS _id, "
                    + KhadmaContract.COL_PRESTATAIRE_ID + ", "
                    + KhadmaContract.COL_DATE + ", "
                    + KhadmaContract.COL_HEURE_DEBUT + ", "
                    + KhadmaContract.COL_HEURE_FIN + ", "
                    + KhadmaContract.COL_STATUT
                    + " FROM " + KhadmaContract.TABLE_DISPONIBILITES;

    private static final String ORDRE_PAR_DEFAUT =
            " ORDER BY " + KhadmaContract.COL_DATE + " ASC, " + KhadmaContract.COL_HEURE_DEBUT + " ASC";

    private final KhadmaDbHelper dbHelper;

    public DisponibiliteDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long ajouter(long prestataireId, String date, String heureDebut, String heureFin) {
        return ajouter(prestataireId, date, heureDebut, heureFin, KhadmaContract.STATUT_LIBRE);
    }

    public long ajouter(long prestataireId, String date, String heureDebut, String heureFin, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
        values.put(KhadmaContract.COL_DATE, date);
        values.put(KhadmaContract.COL_HEURE_DEBUT, heureDebut);
        values.put(KhadmaContract.COL_HEURE_FIN, heureFin);
        values.put(KhadmaContract.COL_STATUT, statut);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_DISPONIBILITES, null, values);
    }

    public Cursor lister() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    public Cursor listerParPrestataire(long prestataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_PRESTATAIRE_ID + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(prestataireId)});
    }

    public Cursor listerParPrestataireEtDate(long prestataireId, String date) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_PRESTATAIRE_ID + " = ?"
                        + " AND " + KhadmaContract.COL_DATE + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(prestataireId), date});
    }

    public Cursor listerLibresParPrestataireEtDate(long prestataireId, String date) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_PRESTATAIRE_ID + " = ?"
                        + " AND " + KhadmaContract.COL_DATE + " = ?"
                        + " AND " + KhadmaContract.COL_STATUT + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(prestataireId), date, KhadmaContract.STATUT_LIBRE});
    }

    public Cursor trouverParId(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifier(long id, String date, String heureDebut, String heureFin, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_DATE, date);
        values.put(KhadmaContract.COL_HEURE_DEBUT, heureDebut);
        values.put(KhadmaContract.COL_HEURE_FIN, heureFin);
        values.put(KhadmaContract.COL_STATUT, statut);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_DISPONIBILITES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifierStatut(long id, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_STATUT, statut);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_DISPONIBILITES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int supprimer(long id) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_DISPONIBILITES,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public Cursor listerLibresAvecPrestataire() {
        String sql = "SELECT d." + KhadmaContract.COL_ID + " AS _id, "
                + "d." + KhadmaContract.COL_PRESTATAIRE_ID + ", "
                + "d." + KhadmaContract.COL_DATE + ", "
                + "d." + KhadmaContract.COL_HEURE_DEBUT + ", "
                + "d." + KhadmaContract.COL_HEURE_FIN + ", "
                + "d." + KhadmaContract.COL_STATUT + ", "
                + "p." + KhadmaContract.COL_METIER + ", "
                + "u." + KhadmaContract.COL_NOM + " AS nom_prestataire, "
                + "u." + KhadmaContract.COL_VILLE + " AS ville_prestataire "
                + "FROM " + KhadmaContract.TABLE_DISPONIBILITES + " d "
                + "INNER JOIN " + KhadmaContract.TABLE_PRESTATAIRES + " p "
                + "ON p." + KhadmaContract.COL_ID + " = d." + KhadmaContract.COL_PRESTATAIRE_ID + " "
                + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u "
                + "ON u." + KhadmaContract.COL_ID + " = p." + KhadmaContract.COL_UTILISATEUR_ID + " "
                + "WHERE d." + KhadmaContract.COL_STATUT + " = ? "
                + "ORDER BY d." + KhadmaContract.COL_DATE + " ASC, d." + KhadmaContract.COL_HEURE_DEBUT + " ASC";
        return dbHelper.getReadableDatabase().rawQuery(sql, new String[]{KhadmaContract.STATUT_LIBRE});
    }
}
