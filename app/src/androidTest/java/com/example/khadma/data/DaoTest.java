package com.example.khadma.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.khadma.modele.Prestataire;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DaoTest {

    private static final String BASE = "test_khadma.db";
    private static final String APPROUVE = KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE;

    private Context context;
    private KhadmaDbHelper helper;
    private UtilisateurDao users;
    private PrestataireDao providers;
    private DisponibiliteDao slots;
    private ReservationDao bookings;

    @Before
    public void ouvrir() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(BASE);
        helper = new KhadmaDbHelper(context, BASE);
        users = new UtilisateurDao(helper);
        providers = new PrestataireDao(helper);
        slots = new DisponibiliteDao(helper);
        bookings = new ReservationDao(helper);
    }

    @After
    public void fermer() {
        helper.close();
        context.deleteDatabase(BASE);
    }

    private long client(String email) {
        return users.registerUser("Client", email, "secret1", "0600000001", "Rabat",
                KhadmaContract.ROLE_CLIENT, null, null, null);
    }

    private long prestataire(String email) {
        long id = users.registerUser("Pro " + email, email, "secret1", "0600000002", "Casablanca",
                KhadmaContract.ROLE_PRESTATAIRE, KhadmaContract.METIER_PLOMBERIE, "desc", "centre");
        return providers.getProviderByUserId(id).getId();
    }

    @Test
    public void baseInitiale_sansMock() {
        assertEquals(1, users.countUsers());
        assertNotNull(users.authenticateUser(KhadmaDbHelper.ADMIN_EMAIL,
                KhadmaDbHelper.ADMIN_MOT_DE_PASSE_INITIAL));
        assertNull(users.authenticateUser(KhadmaDbHelper.ADMIN_EMAIL, "nimporte"));
        assertEquals(3, new CategorieDao(helper).getCategoryNames().size());
        assertTrue(providers.getApprovedProviders(null, null).isEmpty());
    }

    @Test
    public void inscription_etAuthentification() {
        assertTrue(client("c@x.ma") > 0);
        assertEquals(-1L, client("C@X.MA"));
        assertEquals(-1L, users.registerUser("H", "h@x.ma", "secret1", null, null,
                KhadmaContract.ROLE_ADMIN, null, null, null));
        assertNull(users.authenticateUser("inconnu@x.ma", "secret1"));
        assertNull(users.authenticateUser("c@x.ma", "faux"));
        assertNotNull(users.authenticateUser("c@x.ma", "secret1"));
    }

    @Test
    public void prestataireNonApprouve_exclu() {
        long client = client("c@x.ma");
        long pro = prestataire("p@x.ma");
        assertEquals(KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE,
                providers.getProviderById(pro).getStatut());
        long creneau = slots.addAvailability(pro, "2099-01-10", "09:00", "11:00");
        for (String statut : new String[]{KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE,
                KhadmaContract.PRESTATIAIRE_STATUT_REFUSE,
                KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU}) {
            providers.updateProviderStatus(pro, statut, "motif");
            assertTrue(providers.getApprovedProviders(null, null).isEmpty());
            assertEquals(0, compter(slots.getBookableSlots(-1L)));
            assertEquals(-1L, bookings.createBooking(client, creneau, "adresse", null));
        }
        providers.updateProviderStatus(pro, APPROUVE, null);
        assertEquals(1, providers.getApprovedProviders(KhadmaContract.METIER_PLOMBERIE, "casa").size());
        assertTrue(providers.getApprovedProviders(null, "%").isEmpty());
        assertTrue(bookings.createBooking(client, creneau, "adresse", null) > 0);
    }

    @Test
    public void reservations_conflitsPasseEtReport() {
        long client = client("c@x.ma");
        long autre = client("d@x.ma");
        long pro = prestataire("p@x.ma");
        long pro2 = prestataire("q@x.ma");
        providers.updateProviderStatus(pro, APPROUVE, null);
        providers.updateProviderStatus(pro2, APPROUVE, null);
        assertEquals(-1L, slots.addAvailability(pro, "2000-01-10", "09:00", "11:00"));
        long a = slots.addAvailability(pro, "2099-01-10", "09:00", "11:00");
        assertEquals(-1L, slots.addAvailability(pro, "2099-01-10", "10:00", "12:00"));
        long b = slots.addAvailability(pro2, "2099-01-10", "10:00", "12:00");

        long r = bookings.createBooking(client, a, "adresse", null);
        assertTrue(r > 0);
        assertEquals(-1L, bookings.createBooking(autre, a, "adresse", null));
        assertEquals("chevauchement client", -1L, bookings.createBooking(client, b, "adresse", null));
        assertEquals(0, slots.deleteAvailability(a));

        assertFalse(bookings.updateBookingSchedule(r, "2000-01-01", "09:00"));
        assertTrue(bookings.updateBookingSchedule(r, "2099-01-11", "14:00"));
        assertEquals("16:00", bookings.getBookingById(r).heureFin);
        assertEquals("ancien créneau libéré", 1,
                compter(slots.getAvailableSlotsForDate(pro, "2099-01-10")));

        assertEquals(0, bookings.updateBookingStatus(r, KhadmaContract.STATUT_TERMINEE));
        assertEquals(1, bookings.updateBookingStatus(r, KhadmaContract.STATUT_ACCEPTEE));
        assertEquals(1, bookings.getBookingsCountByStatus(KhadmaContract.STATUT_ACCEPTEE,
                0L, System.currentTimeMillis() + 60_000));
        assertEquals(0, bookings.getBookingsCountByStatus(KhadmaContract.STATUT_ACCEPTEE, 0L, 1L));
    }

    @Test
    public void avis_recalculNoteEtSuppressions() {
        long client = client("c@x.ma");
        long pro = prestataire("p@x.ma");
        providers.updateProviderStatus(pro, APPROUVE, null);
        AvisDao avis = new AvisDao(helper);
        long r1 = terminee(client, pro, "09:00", "10:00");
        long r2 = terminee(client, pro, "11:00", "12:00");
        long a1 = avis.addReview(r1, client, pro, 5, "top");
        assertTrue(a1 > 0);
        assertEquals("un seul avis par réservation", -1L, avis.addReview(r1, client, pro, 1, "x"));
        long a2 = avis.addReview(r2, client, pro, 2, "bof");
        verifierNote(pro, 3.5, 2);
        avis.updateReview(a2, 3, "mieux");
        verifierNote(pro, 4.0, 2);
        avis.deleteReview(a2);
        verifierNote(pro, 5.0, 1);
        bookings.deleteBooking(r1);
        verifierNote(pro, 0.0, 0);
        avis.addReview(r2, client, pro, 4, "ok");
        assertEquals(1, users.deleteUser(client));
        verifierNote(pro, 0.0, 0);
    }

    @Test
    public void messages_rolesCategoriesEtJournal() {
        long client = client("c@x.ma");
        long intrus = client("i@x.ma");
        long pro = prestataire("p@x.ma");
        providers.updateProviderStatus(pro, APPROUVE, null);
        long proUser = providers.getProviderById(pro).getUtilisateurId();
        long r = bookings.createBooking(client,
                slots.addAvailability(pro, "2099-02-01", "09:00", "10:00"), "adresse", null);

        MessageDao messages = new MessageDao(helper);
        long m = messages.sendMessage(r, client, proUser, "Bonjour");
        assertTrue(m > 0);
        assertEquals(-1L, messages.sendMessage(r, intrus, proUser, "spam"));
        assertEquals(1, messages.updateMessageContent(m, "Salut"));
        assertEquals(1, messages.countMessages(r));
        assertEquals(1, messages.deleteMessage(m));

        CategorieDao categories = new CategorieDao(helper);
        long peinture = categories.insertCategory("Peinture", "murs");
        assertEquals(-1L, categories.insertCategory("peinture", "doublon"));
        assertEquals(1, categories.deleteCategory(peinture));
        long plomberie = idCategorie(KhadmaContract.METIER_PLOMBERIE);
        assertEquals("catégorie utilisée", 0, categories.deleteCategory(plomberie));
        assertEquals(1, categories.updateCategory(plomberie, "Sanitaire", ""));
        assertEquals("Sanitaire", providers.getProviderById(pro).getMetier());

        long admin = users.getUserByEmail(KhadmaDbHelper.ADMIN_EMAIL).getId();
        assertEquals("dernier admin", 0, users.deleteUser(admin));
        assertEquals(0, users.setUserActive(admin, false));
        assertEquals(0, users.updateUserRole(admin, KhadmaContract.ROLE_CLIENT));
        assertEquals(1, users.updateUserRole(intrus, KhadmaContract.ROLE_PRESTATAIRE));
        assertEquals(KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE,
                providers.getProviderByUserId(intrus).getStatut());
        users.setUserActive(proUser, false);
        assertTrue(providers.getApprovedProviders(null, null).isEmpty());
        assertEquals(1, providers.deleteProvider(pro));
        assertEquals(KhadmaContract.ROLE_CLIENT, users.getUserById(proUser).getRole());

        AdminLogDao journal = new AdminLogDao(helper);
        journal.logAdminAction(admin, "TEST", "UTILISATEUR", client, null);
        assertEquals(1, compter(journal.getRecentAdminLogs(5)));
        assertEquals(1, journal.clearOldAdminLogs(System.currentTimeMillis() + 1000));
    }

    @Test
    public void migration_depuisVersion5_conserveLesDonnees() {
        helper.close();
        context.deleteDatabase(BASE);
        SQLiteDatabase v5 = context.openOrCreateDatabase(BASE, Context.MODE_PRIVATE, null);
        v5.execSQL("CREATE TABLE utilisateurs (id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT NOT NULL,"
                + " email TEXT NOT NULL COLLATE NOCASE UNIQUE, telephone TEXT, role TEXT NOT NULL,"
                + " ville TEXT, date_creation TEXT)");
        v5.execSQL("CREATE TABLE prestataires (id INTEGER PRIMARY KEY, utilisateur_id INTEGER)");
        v5.execSQL("CREATE TABLE reservations (id INTEGER PRIMARY KEY)");
        v5.execSQL("INSERT INTO utilisateurs (nom, email, role) VALUES"
                + " ('Admin', 'admin@khadma.local', 'ADMIN'), ('Ancien', 'a@x.ma', 'CLIENT')");
        v5.setVersion(5);
        v5.close();

        helper = new KhadmaDbHelper(context, BASE);
        users = new UtilisateurDao(helper);
        assertEquals(2, users.countUsers());
        assertNotNull(users.authenticateUser(KhadmaDbHelper.ADMIN_EMAIL,
                KhadmaDbHelper.ADMIN_MOT_DE_PASSE_INITIAL));
        assertNotNull("adopte le premier mot de passe", users.authenticateUser("a@x.ma", "nouveau1"));
        assertNull(users.authenticateUser("a@x.ma", "autre123"));
    }

    private long terminee(long client, long pro, String debut, String fin) {
        long r = bookings.createBooking(client,
                slots.addAvailability(pro, "2099-03-01", debut, fin), "adresse", null);
        bookings.updateBookingStatus(r, KhadmaContract.STATUT_ACCEPTEE);
        bookings.updateBookingStatus(r, KhadmaContract.STATUT_TERMINEE);
        return r;
    }

    private void verifierNote(long pro, double note, int nombre) {
        Prestataire p = providers.getProviderById(pro);
        assertEquals(note, p.getNoteMoyenne(), 0.001);
        assertEquals(nombre, p.getNombreAvis());
    }

    private long idCategorie(String nom) {
        Cursor c = new CategorieDao(helper).getAllCategories();
        try {
            while (c.moveToNext()) {
                if (nom.equals(c.getString(1))) {
                    return c.getLong(0);
                }
            }
            return -1L;
        } finally {
            c.close();
        }
    }

    private static int compter(Cursor c) {
        try {
            return c.getCount();
        } finally {
            c.close();
        }
    }
}
