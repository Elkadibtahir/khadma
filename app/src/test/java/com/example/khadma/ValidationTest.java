package com.example.khadma;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.khadma.util.MotDePasse;
import com.example.khadma.util.Validation;

import org.junit.Test;

public class ValidationTest {

    @Test
    public void saisies() {
        assertTrue(Validation.emailValide("a.b@khadma.local"));
        assertFalse(Validation.emailValide("abc@"));
        assertTrue(Validation.telephoneValide("+212 6 12 34 56 78"));
        assertFalse(Validation.telephoneValide("12ab"));
        assertFalse(Validation.motDePasseValide("12345"));
        assertTrue(Validation.noteValide(5f));
        assertFalse(Validation.noteValide(0f));
    }

    @Test
    public void creneaux() {
        assertTrue(Validation.creneauValide("2099-01-10", "09:00", "11:00"));
        assertFalse(Validation.creneauValide("2000-01-10", "09:00", "11:00"));
        assertFalse(Validation.creneauValide("2099-01-10", "11:00", "09:00"));
        assertFalse(Validation.creneauValide("2099-02-30", "09:00", "11:00"));
        assertFalse(Validation.creneauValide("2099-01-10", "9:00", "11:00"));
    }

    @Test
    public void motDePasseSale() {
        String empreinte = MotDePasse.hacher("secret123");
        assertNotEquals(empreinte, MotDePasse.hacher("secret123"));
        assertTrue(MotDePasse.verifier("secret123", empreinte));
        assertFalse(MotDePasse.verifier("secret124", empreinte));
    }
}
