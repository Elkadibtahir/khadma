package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.khadma.util.Validation;

public class DisponibiliteDao {

    private static final String COLONNES =
            "d." + KhadmaContract.COL_ID + " AS _id, "
                    + "d." + KhadmaContract.COL_PRESTATAIRE_ID + ", "
                    + "d." + KhadmaContract.COL_DATE + ", "
                    + "d." + KhadmaContract.COL_HEURE_DEBUT + ", "
                    + "d." + KhadmaContract.COL_HEURE_FIN + ", "
                    + "d." + KhadmaContract.COL_STATUT;

    private static final String REQUETE_SELECTION =
            "SELECT " + COLONNES + " FROM " + KhadmaContract.TABLE_DISPONIBILITES + " d";

    private static final String ORDRE_PAR_DEFAUT = " ORDER BY d.date ASC, d.heure_debut ASC";

    /** Créneau libre, futur, et sans réservation active qui le chevauche. */
    private static final String RESERVABLE =
            " d.statut = 'LIBRE'"
                    + " AND datetime(d.date || ' ' || d.heure_debut) > datetime('now', 'localtime')"
                    + " AND NOT EXISTS (SELECT 1 FROM reservations r WHERE r.prestataire_id = d.prestataire_id"
                    + " AND r.date_reservation = d.date AND r.statut IN ('EN_ATTENTE', 'ACCEPTEE')"
                    + " AND r.heure_debut < d.heure_fin AND r.heure_fin > d.heure_debut)";

    private final KhadmaDbHelper dbHelper;

    public DisponibiliteDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /** Retourne -1 si le créneau est invalide, passé ou chevauche un autre créneau. */
    public long addAvailability(long prestataireId, String date, String heureDebut, String heureFin) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (!Validation.creneauValide(date, heureDebut, heureFin)
                || chevauche(db, prestataireId, date, heureDebut, heureFin, -1L)) {
            return -1L;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
        values.put(KhadmaContract.COL_DATE, date);
        values.put(KhadmaContract.COL_HEURE_DEBUT, heureDebut);
        values.put(KhadmaContract.COL_HEURE_FIN, heureFin);
        values.put(KhadmaContract.COL_STATUT, KhadmaContract.STATUT_LIBRE);
        return db.insert(KhadmaContract.TABLE_DISPONIBILITES, null, values);
    }

    public Cursor getAvailabilitiesByProvider(long prestataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE d.prestataire_id = ?" + ORDRE_PAR_DEFAUT,
                Sql.texte(prestataireId));
    }

    public Cursor getAvailableSlotsForDate(long prestataireId, String date) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE d.prestataire_id = ? AND d.date = ? AND" + RESERVABLE
                        + ORDRE_PAR_DEFAUT,
                Sql.texte(prestataireId, date));
    }

    /** Créneaux réservables des prestataires approuvés ; prestataireId = -1 pour tous. */
    public Cursor getBookableSlots(long prestataireId) {
        String sql = "SELECT " + COLONNES + ", p.metier, u.nom AS nom_prestataire, "
                + "u.ville AS ville_prestataire "
                + "FROM " + KhadmaContract.TABLE_DISPONIBILITES + " d "
                + "INNER JOIN " + KhadmaContract.TABLE_PRESTATAIRES + " p ON p.id = d.prestataire_id "
                + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u ON u.id = p.utilisateur_id "
                + "WHERE p.statut_prestataire = 'APPROUVE' AND u.actif = 1 AND" + RESERVABLE
                + (prestataireId == -1L ? "" : " AND d.prestataire_id = " + prestataireId)
                + ORDRE_PAR_DEFAUT;
        return dbHelper.getReadableDatabase().rawQuery(sql, null);
    }

    public Cursor getAvailabilityById(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE d.id = ?", Sql.texte(id));
    }

    public int toggleSlotBooked(long creneauId, boolean reserve) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_STATUT,
                reserve ? KhadmaContract.STATUT_RESERVE : KhadmaContract.STATUT_LIBRE);
        return Sql.modifier(dbHelper.getWritableDatabase(),
                KhadmaContract.TABLE_DISPONIBILITES, creneauId, values);
    }

    /** Seul un créneau libre est modifiable. */
    public int updateAvailability(long creneauId, String date, String heureDebut, String heureFin) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long prestataireId = Sql.entier(db, "SELECT prestataire_id FROM "
                + KhadmaContract.TABLE_DISPONIBILITES + " WHERE id = ?", creneauId);
        if (!Validation.creneauValide(date, heureDebut, heureFin)
                || chevauche(db, prestataireId, date, heureDebut, heureFin, creneauId)) {
            return 0;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_DATE, date);
        values.put(KhadmaContract.COL_HEURE_DEBUT, heureDebut);
        values.put(KhadmaContract.COL_HEURE_FIN, heureFin);
        return db.update(KhadmaContract.TABLE_DISPONIBILITES, values, "id = ? AND statut = ?",
                Sql.texte(creneauId, KhadmaContract.STATUT_LIBRE));
    }

    public int deleteAvailability(long creneauId) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_DISPONIBILITES,
                "id = ? AND statut = ? AND NOT EXISTS (SELECT 1 FROM reservations"
                        + " WHERE disponibilite_id = ? AND statut IN (?, ?))",
                Sql.texte(creneauId, KhadmaContract.STATUT_LIBRE, creneauId,
                        KhadmaContract.STATUT_EN_ATTENTE, KhadmaContract.STATUT_ACCEPTEE));
    }

    private static boolean chevauche(SQLiteDatabase db, long prestataireId, String date,
                                     String debut, String fin, long idExclu) {
        return Sql.existe(db, "SELECT 1 FROM " + KhadmaContract.TABLE_DISPONIBILITES
                        + " WHERE prestataire_id = ? AND date = ? AND heure_debut < ? AND heure_fin > ?"
                        + " AND id != ?",
                prestataireId, date, fin, debut, idExclu);
    }
}
