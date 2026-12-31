package com.example.khadma.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ReservationDaoTest {

    private static final String NOM_BASE_TEST = "reservation-dao-test.db";

    private Context context;
    private KhadmaDbHelper dbHelper;
    private ReservationDao reservationDao;
    private long clientId;
    private long prestataireId;
    private long disponibiliteId;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(NOM_BASE_TEST);
        dbHelper = new KhadmaDbHelper(context, NOM_BASE_TEST);
        reservationDao = new ReservationDao(dbHelper);
        creerDonneesDeTest(KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE);
    }

    @After
    public void tearDown() {
        dbHelper.close();
        context.deleteDatabase(NOM_BASE_TEST);
    }

    @Test
    public void reserverCreneauEstAtomiqueEtAnnulerLeLibere() {
        long reservationId = reservationDao.createBooking(clientId, disponibiliteId, "Adresse", null);

        assertTrue(reservationId > 0);
        assertEquals(-1L, reservationDao.createBooking(clientId, disponibiliteId, "Autre adresse", null));
        assertEquals(KhadmaContract.STATUT_RESERVE, lireStatutDisponibilite());

        assertEquals(1, reservationDao.updateBookingStatus(reservationId, KhadmaContract.STATUT_ANNULEE));
        assertEquals(KhadmaContract.STATUT_LIBRE, lireStatutDisponibilite());
        assertTrue(reservationDao.createBooking(clientId, disponibiliteId, "Adresse", null) > 0);
    }

    @Test
    public void refuserLibereLeCreneauEtUneReservationTermineeNeLeLiberePas() {
        long reservationId = reservationDao.createBooking(clientId, disponibiliteId, "Adresse", null);
        assertEquals(1, reservationDao.updateBookingStatus(reservationId, KhadmaContract.STATUT_REFUSEE));
        assertEquals(KhadmaContract.STATUT_LIBRE, lireStatutDisponibilite());

        long secondeReservationId = reservationDao.createBooking(clientId, disponibiliteId, "Adresse", null);
        assertEquals(1, reservationDao.updateBookingStatus(secondeReservationId, KhadmaContract.STATUT_ACCEPTEE));
        assertEquals(1, reservationDao.updateBookingStatus(secondeReservationId, KhadmaContract.STATUT_TERMINEE));
        assertEquals(KhadmaContract.STATUT_RESERVE, lireStatutDisponibilite());
    }

    @Test
    public void transitionInvalideEtPrestataireNonApprouveSontRefuses() {
        long reservationId = reservationDao.createBooking(clientId, disponibiliteId, "Adresse", null);
        assertEquals(0, reservationDao.updateBookingStatus(reservationId, KhadmaContract.STATUT_TERMINEE));
        assertEquals(KhadmaContract.STATUT_EN_ATTENTE, lireStatutReservation(reservationId));
        assertEquals(1, reservationDao.updateBookingStatus(reservationId, KhadmaContract.STATUT_ANNULEE));

        dbHelper.getWritableDatabase().execSQL(
                "UPDATE " + KhadmaContract.TABLE_PRESTATAIRES + " SET "
                        + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ? WHERE "
                        + KhadmaContract.COL_ID + " = ?",
                new Object[]{KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU, prestataireId});
        assertEquals(-1L, reservationDao.createBooking(clientId, disponibiliteId, "Adresse", null));
    }

    private void creerDonneesDeTest(String statutPrestataire) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues utilisateur = new ContentValues();
        utilisateur.put(KhadmaContract.COL_NOM, "Client test");
        utilisateur.put(KhadmaContract.COL_EMAIL, "client@test.local");
        utilisateur.put(KhadmaContract.COL_ROLE, KhadmaContract.ROLE_CLIENT);
        clientId = db.insertOrThrow(KhadmaContract.TABLE_UTILISATEURS, null, utilisateur);

        ContentValues utilisateurPrestataire = new ContentValues();
        utilisateurPrestataire.put(KhadmaContract.COL_NOM, "Prestataire test");
        utilisateurPrestataire.put(KhadmaContract.COL_EMAIL, "prestataire@test.local");
        utilisateurPrestataire.put(KhadmaContract.COL_ROLE, KhadmaContract.ROLE_PRESTATAIRE);
        long utilisateurPrestataireId = db.insertOrThrow(
                KhadmaContract.TABLE_UTILISATEURS, null, utilisateurPrestataire);

        ContentValues prestataire = new ContentValues();
        prestataire.put(KhadmaContract.COL_UTILISATEUR_ID, utilisateurPrestataireId);
        prestataire.put(KhadmaContract.COL_METIER, KhadmaContract.METIER_PLOMBERIE);
        prestataire.put(KhadmaContract.COL_STATUT_PRESTATAIRE, statutPrestataire);
        prestataireId = db.insertOrThrow(KhadmaContract.TABLE_PRESTATAIRES, null, prestataire);

        ContentValues disponibilite = new ContentValues();
        disponibilite.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
        disponibilite.put(KhadmaContract.COL_DATE, "2099-06-01");
        disponibilite.put(KhadmaContract.COL_HEURE_DEBUT, "09:00");
        disponibilite.put(KhadmaContract.COL_HEURE_FIN, "10:00");
        disponibilite.put(KhadmaContract.COL_STATUT, KhadmaContract.STATUT_LIBRE);
        disponibiliteId = db.insertOrThrow(
                KhadmaContract.TABLE_DISPONIBILITES, null, disponibilite);
    }

    private String lireStatutDisponibilite() {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT " + KhadmaContract.COL_STATUT + " FROM "
                        + KhadmaContract.TABLE_DISPONIBILITES + " WHERE "
                        + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(disponibiliteId)});
        try {
            assertTrue(cursor.moveToFirst());
            return cursor.getString(0);
        } finally {
            cursor.close();
        }
    }

    private String lireStatutReservation(long reservationId) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT " + KhadmaContract.COL_STATUT + " FROM "
                        + KhadmaContract.TABLE_RESERVATIONS + " WHERE "
                        + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(reservationId)});
        try {
            assertTrue(cursor.moveToFirst());
            return cursor.getString(0);
        } finally {
            cursor.close();
        }
    }
}
