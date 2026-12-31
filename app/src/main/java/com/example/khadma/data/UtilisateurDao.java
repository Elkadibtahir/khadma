package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.khadma.modele.Utilisateur;
import com.example.khadma.util.MotDePasse;
import com.example.khadma.util.Validation;

import java.util.ArrayList;
import java.util.List;

public class UtilisateurDao {

    private static final String REQUETE_SELECTION =
            "SELECT " + KhadmaContract.COL_ID + " AS _id, "
                    + KhadmaContract.COL_NOM + ", "
                    + KhadmaContract.COL_EMAIL + ", "
                    + KhadmaContract.COL_TELEPHONE + ", "
                    + KhadmaContract.COL_ROLE + ", "
                    + KhadmaContract.COL_VILLE + ", "
                    + KhadmaContract.COL_ACTIF
                    + " FROM " + KhadmaContract.TABLE_UTILISATEURS;

    private final KhadmaDbHelper dbHelper;

    public UtilisateurDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /** Retourne l'identifiant créé, ou -1 (saisie invalide ou e-mail déjà utilisé). */
    public long insertUser(String nom, String email, String motDePasse, String telephone,
                           String role, String ville) {
        if (nom == null || nom.trim().isEmpty() || !Validation.emailValide(email)
                || !Validation.motDePasseValide(motDePasse) || !roleValide(role)) {
            return -1L;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOM, nom.trim());
        values.put(KhadmaContract.COL_EMAIL, email.trim());
        values.put(KhadmaContract.COL_MOT_DE_PASSE, MotDePasse.hacher(motDePasse));
        values.put(KhadmaContract.COL_TELEPHONE, telephone);
        values.put(KhadmaContract.COL_ROLE, role);
        values.put(KhadmaContract.COL_VILLE, ville);
        values.put(KhadmaContract.COL_DATE_CREATION, Sql.maintenant());
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_UTILISATEURS, null, values);
    }

    /** Inscription publique : jamais ADMIN, et un prestataire démarre toujours EN_ATTENTE. */
    public long registerUser(String nom, String email, String motDePasse, String telephone,
                             String ville, String role, String metier, String description,
                             String zoneIntervention) {
        if (KhadmaContract.ROLE_ADMIN.equals(role)) {
            return -1L;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            long id = insertUser(nom, email, motDePasse, telephone, role, ville);
            if (id == -1L) {
                return -1L;
            }
            if (KhadmaContract.ROLE_PRESTATAIRE.equals(role)
                    && new PrestataireDao(dbHelper).createProviderProfile(
                    id, metier, description, zoneIntervention, null, null) == -1L) {
                return -1L;
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public Utilisateur getUserById(long id) {
        return unique(REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_ID + " = ?",
                String.valueOf(id));
    }

    public Utilisateur getUserByEmail(String email) {
        return unique(REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_EMAIL + " = ?",
                email == null ? "" : email.trim());
    }

    /**
     * Vérifie le couple e-mail / mot de passe. Un compte hérité d'une ancienne version
     * (sans mot de passe) adopte celui saisi à la première connexion.
     */
    public Utilisateur authenticateUser(String email, String motDePasse) {
        Utilisateur utilisateur = getUserByEmail(email);
        if (utilisateur == null) {
            return null;
        }
        String empreinte = empreinte(utilisateur.getId());
        if (empreinte == null) {
            return updatePassword(utilisateur.getId(), motDePasse) ? utilisateur : null;
        }
        return MotDePasse.verifier(motDePasse, empreinte) ? utilisateur : null;
    }

    public Cursor getAllUsers() {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " ORDER BY " + KhadmaContract.COL_NOM
                        + " COLLATE NOCASE, " + KhadmaContract.COL_ID, null);
    }

    public Cursor getUsersByRole(String role) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_ROLE + " = ?"
                        + " ORDER BY " + KhadmaContract.COL_NOM + " COLLATE NOCASE",
                new String[]{role});
    }

    public int updateUserProfile(long id, String nom, String telephone, String ville) {
        if (nom == null || nom.trim().isEmpty()) {
            return 0;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOM, nom.trim());
        values.put(KhadmaContract.COL_TELEPHONE, telephone);
        values.put(KhadmaContract.COL_VILLE, ville);
        return Sql.modifier(dbHelper.getWritableDatabase(), KhadmaContract.TABLE_UTILISATEURS, id, values);
    }

    public boolean updatePassword(long id, String nouveauMotDePasse) {
        if (!Validation.motDePasseValide(nouveauMotDePasse)) {
            return false;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_MOT_DE_PASSE, MotDePasse.hacher(nouveauMotDePasse));
        return Sql.modifier(dbHelper.getWritableDatabase(),
                KhadmaContract.TABLE_UTILISATEURS, id, values) == 1;
    }

    public boolean checkPassword(long id, String motDePasse) {
        String empreinte = empreinte(id);
        return empreinte != null && MotDePasse.verifier(motDePasse, empreinte);
    }

    /** Devenir prestataire crée un profil EN_ATTENTE ; quitter ce rôle supprime le profil. */
    public int updateUserRole(long id, String role) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Utilisateur utilisateur = getUserById(id);
            if (utilisateur == null || !roleValide(role)
                    || (!KhadmaContract.ROLE_ADMIN.equals(role) && estDernierAdmin(utilisateur))) {
                return 0;
            }
            PrestataireDao prestataireDao = new PrestataireDao(dbHelper);
            if (KhadmaContract.ROLE_PRESTATAIRE.equals(role)) {
                if (prestataireDao.getProviderByUserId(id) == null) {
                    prestataireDao.createProviderProfile(id, "", null, null, null, null);
                }
            } else {
                db.delete(KhadmaContract.TABLE_PRESTATAIRES,
                        KhadmaContract.COL_UTILISATEUR_ID + " = ?", Sql.texte(id));
            }
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_ROLE, role);
            int lignes = Sql.modifier(db, KhadmaContract.TABLE_UTILISATEURS, id, values);
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    public int setUserActive(long id, boolean actif) {
        Utilisateur utilisateur = getUserById(id);
        if (utilisateur == null || (!actif && estDernierAdmin(utilisateur))) {
            return 0;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_ACTIF, actif ? 1 : 0);
        return Sql.modifier(dbHelper.getWritableDatabase(), KhadmaContract.TABLE_UTILISATEURS, id, values);
    }

    /** Supprime le compte, libère ses créneaux réservés et recalcule les notes impactées. */
    public int deleteUser(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Utilisateur utilisateur = getUserById(id);
            if (utilisateur == null || estDernierAdmin(utilisateur)) {
                return 0;
            }
            List<Long> notes = new ArrayList<>();
            Cursor cursor = db.rawQuery("SELECT DISTINCT " + KhadmaContract.COL_PRESTATAIRE_ID
                    + " FROM " + KhadmaContract.TABLE_AVIS
                    + " WHERE " + KhadmaContract.COL_CLIENT_ID + " = ?", Sql.texte(id));
            try {
                while (cursor.moveToNext()) {
                    notes.add(cursor.getLong(0));
                }
            } finally {
                cursor.close();
            }
            db.execSQL("UPDATE " + KhadmaContract.TABLE_DISPONIBILITES
                            + " SET " + KhadmaContract.COL_STATUT + " = ?"
                            + " WHERE " + KhadmaContract.COL_ID + " IN (SELECT "
                            + KhadmaContract.COL_DISPONIBILITE_ID + " FROM "
                            + KhadmaContract.TABLE_RESERVATIONS + " WHERE "
                            + KhadmaContract.COL_CLIENT_ID + " = ? AND "
                            + KhadmaContract.COL_STATUT + " IN (?, ?))",
                    new Object[]{KhadmaContract.STATUT_LIBRE, id,
                            KhadmaContract.STATUT_EN_ATTENTE, KhadmaContract.STATUT_ACCEPTEE});
            int lignes = db.delete(KhadmaContract.TABLE_UTILISATEURS,
                    KhadmaContract.COL_ID + " = ?", Sql.texte(id));
            for (long prestataireId : notes) {
                AvisDao.recalculer(db, prestataireId);
            }
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    public int countUsers() {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS);
    }

    public int countUsersByRole(String role) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS
                        + " WHERE " + KhadmaContract.COL_ROLE + " = ?", role);
    }

    public int countUsersCreated(long debut, long fin) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS
                        + " WHERE " + Sql.entre(KhadmaContract.COL_DATE_CREATION), debut, fin);
    }

    private boolean estDernierAdmin(Utilisateur utilisateur) {
        return KhadmaContract.ROLE_ADMIN.equals(utilisateur.getRole()) && utilisateur.isActif()
                && Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS
                        + " WHERE " + KhadmaContract.COL_ROLE + " = ? AND "
                        + KhadmaContract.COL_ACTIF + " = 1", KhadmaContract.ROLE_ADMIN) <= 1;
    }

    private static boolean roleValide(String role) {
        return KhadmaContract.ROLE_CLIENT.equals(role)
                || KhadmaContract.ROLE_PRESTATAIRE.equals(role)
                || KhadmaContract.ROLE_ADMIN.equals(role);
    }

    private String empreinte(long id) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT " + KhadmaContract.COL_MOT_DE_PASSE + " FROM "
                        + KhadmaContract.TABLE_UTILISATEURS
                        + " WHERE " + KhadmaContract.COL_ID + " = ?", Sql.texte(id));
        try {
            return cursor.moveToFirst() && !cursor.isNull(0) ? cursor.getString(0) : null;
        } finally {
            cursor.close();
        }
    }

    private Utilisateur unique(String sql, String argument) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(sql, new String[]{argument});
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            return new Utilisateur(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getString(4), cursor.getString(5),
                    cursor.getInt(6) == 1);
        } finally {
            cursor.close();
        }
    }
}
