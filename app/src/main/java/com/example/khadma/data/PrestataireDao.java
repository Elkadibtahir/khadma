package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.khadma.modele.Prestataire;

import java.util.ArrayList;
import java.util.List;

public class PrestataireDao {

    private static final String REQUETE_SELECTION =
            "SELECT p." + KhadmaContract.COL_ID + " AS _id, "
                    + "p." + KhadmaContract.COL_UTILISATEUR_ID + ", "
                    + "p." + KhadmaContract.COL_METIER + ", "
                    + "p." + KhadmaContract.COL_DESCRIPTION + ", "
                    + "p." + KhadmaContract.COL_ZONE_INTERVENTION + ", "
                    + "p." + KhadmaContract.COL_NOTE_MOYENNE + ", "
                    + "p." + KhadmaContract.COL_NOMBRE_AVIS + ", "
                    + "p." + KhadmaContract.COL_LATITUDE + ", "
                    + "p." + KhadmaContract.COL_LONGITUDE + ", "
                    + "p." + KhadmaContract.COL_STATUT_PRESTATAIRE + ", "
                    + "p." + KhadmaContract.COL_MOTIF_STATUT + ", "
                    + "u." + KhadmaContract.COL_NOM + " AS nom, "
                    + "u." + KhadmaContract.COL_EMAIL + " AS email, "
                    + "u." + KhadmaContract.COL_TELEPHONE + " AS telephone, "
                    + "u." + KhadmaContract.COL_VILLE + " AS ville "
                    + "FROM " + KhadmaContract.TABLE_PRESTATAIRES + " p "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u "
                    + "ON u." + KhadmaContract.COL_ID + " = p." + KhadmaContract.COL_UTILISATEUR_ID;

    private static final String ORDRE_PAR_DEFAUT =
            " ORDER BY p." + KhadmaContract.COL_NOTE_MOYENNE + " DESC, "
                    + "u." + KhadmaContract.COL_NOM + " COLLATE NOCASE";

    private static final String APPROUVE_ET_ACTIF =
            " WHERE p." + KhadmaContract.COL_STATUT_PRESTATAIRE + " = '"
                    + KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE + "'"
                    + " AND u." + KhadmaContract.COL_ACTIF + " = 1";

    private final KhadmaDbHelper dbHelper;

    public PrestataireDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /** Le statut initial est toujours EN_ATTENTE. */
    public long createProviderProfile(long utilisateurId, String metier, String description,
                                      String zoneIntervention, Double latitude, Double longitude) {
        ContentValues values = valeursProfil(metier, description, zoneIntervention, latitude, longitude);
        values.put(KhadmaContract.COL_UTILISATEUR_ID, utilisateurId);
        values.put(KhadmaContract.COL_STATUT_PRESTATAIRE, KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE);
        values.put(KhadmaContract.COL_DATE_CREATION, Sql.maintenant());
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_PRESTATAIRES, null, values);
    }

    public Prestataire getProviderById(long id) {
        return unique(" WHERE p." + KhadmaContract.COL_ID + " = ?", id);
    }

    public Prestataire getProviderByUserId(long utilisateurId) {
        return unique(" WHERE p." + KhadmaContract.COL_UTILISATEUR_ID + " = ?", utilisateurId);
    }

    /** Catalogue public : uniquement APPROUVE et compte actif, filtré par métier et recherche. */
    public List<Prestataire> getApprovedProviders(String categorie, String recherche) {
        StringBuilder sql = new StringBuilder(REQUETE_SELECTION).append(APPROUVE_ET_ACTIF);
        List<String> args = new ArrayList<>();
        if (categorie != null && !categorie.isEmpty()) {
            sql.append(" AND p.").append(KhadmaContract.COL_METIER).append(" = ?");
            args.add(categorie);
        }
        if (recherche != null && !recherche.trim().isEmpty()) {
            sql.append(" AND (u.nom LIKE ? ESCAPE '\\' OR u.ville LIKE ? ESCAPE '\\'")
                    .append(" OR p.metier LIKE ? ESCAPE '\\' OR p.zone_intervention LIKE ? ESCAPE '\\'")
                    .append(" OR p.description LIKE ? ESCAPE '\\')");
            String motif = "%" + recherche.trim().replace("\\", "\\\\")
                    .replace("%", "\\%").replace("_", "\\_") + "%";
            for (int i = 0; i < 5; i++) {
                args.add(motif);
            }
        }
        return liste(sql.append(ORDRE_PAR_DEFAUT).toString(), args.toArray(new String[0]));
    }

    public List<Prestataire> getTopProviders(int limite) {
        return liste(REQUETE_SELECTION + APPROUVE_ET_ACTIF
                + " AND p." + KhadmaContract.COL_NOMBRE_AVIS + " > 0"
                + ORDRE_PAR_DEFAUT + " LIMIT " + limite, new String[0]);
    }

    public Cursor getAllProviders() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    public Cursor getProvidersByStatus(String statut) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?"
                        + ORDRE_PAR_DEFAUT,
                new String[]{statut});
    }

    public int countProvidersByStatus(String statut) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_PRESTATAIRES
                        + " WHERE " + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?", statut);
    }

    public int countProvidersByStatus(String statut, long debut, long fin) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_PRESTATAIRES
                        + " WHERE " + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ? AND "
                        + Sql.entre(KhadmaContract.COL_DATE_CREATION), statut, debut, fin);
    }

    public int updateProviderProfile(long id, String metier, String description, String zoneIntervention,
                                     Double latitude, Double longitude) {
        return Sql.modifier(dbHelper.getWritableDatabase(), KhadmaContract.TABLE_PRESTATAIRES, id,
                valeursProfil(metier, description, zoneIntervention, latitude, longitude));
    }

    public int updateProviderCoordinates(long id, double latitude, double longitude) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_LATITUDE, latitude);
        values.put(KhadmaContract.COL_LONGITUDE, longitude);
        return Sql.modifier(dbHelper.getWritableDatabase(), KhadmaContract.TABLE_PRESTATAIRES, id, values);
    }

    public int updateProviderStatus(long id, String statut, String motif) {
        if (!KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE.equals(statut)
                && !KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE.equals(statut)
                && !KhadmaContract.PRESTATIAIRE_STATUT_REFUSE.equals(statut)
                && !KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU.equals(statut)) {
            return 0;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_STATUT_PRESTATAIRE, statut);
        values.put(KhadmaContract.COL_MOTIF_STATUT, motif);
        return Sql.modifier(dbHelper.getWritableDatabase(), KhadmaContract.TABLE_PRESTATAIRES, id, values);
    }

    public int updateProviderRatingSummary(long prestataireId, double noteMoyenne, int nombreAvis) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOTE_MOYENNE, noteMoyenne);
        values.put(KhadmaContract.COL_NOMBRE_AVIS, nombreAvis);
        return Sql.modifier(dbHelper.getWritableDatabase(),
                KhadmaContract.TABLE_PRESTATAIRES, prestataireId, values);
    }

    /** Supprime le profil (et ses créneaux, réservations, avis) ; le compte redevient CLIENT. */
    public int deleteProvider(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("UPDATE " + KhadmaContract.TABLE_UTILISATEURS
                            + " SET " + KhadmaContract.COL_ROLE + " = ? WHERE " + KhadmaContract.COL_ID
                            + " = (SELECT " + KhadmaContract.COL_UTILISATEUR_ID + " FROM "
                            + KhadmaContract.TABLE_PRESTATAIRES + " WHERE " + KhadmaContract.COL_ID + " = ?)",
                    new Object[]{KhadmaContract.ROLE_CLIENT, id});
            int lignes = db.delete(KhadmaContract.TABLE_PRESTATAIRES,
                    KhadmaContract.COL_ID + " = ?", Sql.texte(id));
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    private static ContentValues valeursProfil(String metier, String description, String zone,
                                               Double latitude, Double longitude) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_METIER, metier == null ? "" : metier);
        values.put(KhadmaContract.COL_DESCRIPTION, description);
        values.put(KhadmaContract.COL_ZONE_INTERVENTION, zone);
        values.put(KhadmaContract.COL_LATITUDE, latitude);
        values.put(KhadmaContract.COL_LONGITUDE, longitude);
        return values;
    }

    private Prestataire unique(String condition, long argument) {
        List<Prestataire> resultat = liste(REQUETE_SELECTION + condition, Sql.texte(argument));
        return resultat.isEmpty() ? null : resultat.get(0);
    }

    private List<Prestataire> liste(String sql, String[] args) {
        Cursor c = dbHelper.getReadableDatabase().rawQuery(sql, args);
        List<Prestataire> liste = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                Prestataire p = new Prestataire();
                p.setId(c.getLong(0));
                p.setUtilisateurId(c.getLong(1));
                p.setMetier(c.getString(2));
                p.setDescription(c.getString(3));
                p.setZoneIntervention(c.getString(4));
                p.setNoteMoyenne(c.getDouble(5));
                p.setNombreAvis(c.getInt(6));
                p.setLatitude(c.isNull(7) ? null : c.getDouble(7));
                p.setLongitude(c.isNull(8) ? null : c.getDouble(8));
                p.setStatut(c.getString(9));
                p.setMotifStatut(c.getString(10));
                p.setNom(c.getString(11));
                p.setEmail(c.getString(12));
                p.setTelephone(c.getString(13));
                p.setVille(c.getString(14));
                liste.add(p);
            }
        } finally {
            c.close();
        }
        return liste;
    }
}
