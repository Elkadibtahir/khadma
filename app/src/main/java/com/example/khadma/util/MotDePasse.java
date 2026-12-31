package com.example.khadma.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Empreinte PBKDF2 salée, au format « itérations:sel:empreinte ». */
public final class MotDePasse {

    private static final int ITERATIONS = 20000;

    private MotDePasse() {
    }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        return ITERATIONS + ":" + hex(sel) + ":" + hex(deriver(motDePasse, sel, ITERATIONS));
    }

    public static boolean verifier(String motDePasse, String empreinte) {
        String[] parties = empreinte.split(":");
        if (motDePasse == null || motDePasse.isEmpty() || parties.length != 3) {
            return false;
        }
        byte[] calcule = deriver(motDePasse, octets(parties[1]), Integer.parseInt(parties[0]));
        return MessageDigest.isEqual(calcule, octets(parties[2]));
    }

    private static byte[] deriver(String motDePasse, byte[] sel, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, iterations, 160);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] donnees) {
        StringBuilder sb = new StringBuilder();
        for (byte b : donnees) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private static byte[] octets(String hex) {
        byte[] resultat = new byte[hex.length() / 2];
        for (int i = 0; i < resultat.length; i++) {
            resultat[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return resultat;
    }
}
