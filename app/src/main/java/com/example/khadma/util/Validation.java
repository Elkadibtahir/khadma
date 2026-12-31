package com.example.khadma.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/** Validation centralisée des saisies (Java pur, testable en JUnit). */
public final class Validation {

    public static final int LONGUEUR_MIN_MOT_DE_PASSE = 6;

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)+$");
    private static final Pattern TELEPHONE = Pattern.compile("^\\+?[0-9]{8,15}$");
    private static final Pattern DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern HEURE = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    private Validation() {
    }

    public static boolean emailValide(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean telephoneValide(String telephone) {
        return telephone != null && TELEPHONE.matcher(telephone.replaceAll("[\\s.\\-]", "")).matches();
    }

    public static boolean motDePasseValide(String motDePasse) {
        return motDePasse != null && motDePasse.length() >= LONGUEUR_MIN_MOT_DE_PASSE;
    }

    public static boolean noteValide(float note) {
        return note >= 1f && note <= 5f;
    }

    public static boolean heureValide(String heure) {
        return heure != null && HEURE.matcher(heure).matches();
    }

    public static boolean dateValide(String date) {
        if (date == null || !DATE.matcher(date).matches()) {
            return false;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        try {
            format.parse(date);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    /** Date et heures bien formées, fin après début, début dans le futur. */
    public static boolean creneauValide(String date, String debut, String fin) {
        if (!dateValide(date) || !heureValide(debut) || !heureValide(fin) || fin.compareTo(debut) <= 0) {
            return false;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        try {
            return format.parse(date + " " + debut).getTime() > System.currentTimeMillis();
        } catch (ParseException e) {
            return false;
        }
    }
}
