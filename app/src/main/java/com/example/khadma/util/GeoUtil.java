package com.example.khadma.util;

/** Calculs géodésiques pour le tri des prestataires par proximité GPS. */
public final class GeoUtil {

    private static final double RAYON_TERRE_KM = 6371.0;

    private GeoUtil() {
    }

    /** Retourne la distance orthodromique en kilomètres (formule de Haversine) entre deux points GPS. */
    public static double distanceKm(double latitude1, double longitude1,
                                    double latitude2, double longitude2) {
        double differenceLatitude = Math.toRadians(latitude2 - latitude1);
        double differenceLongitude = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(differenceLatitude / 2) * Math.sin(differenceLatitude / 2)
                + Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
                * Math.sin(differenceLongitude / 2) * Math.sin(differenceLongitude / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return RAYON_TERRE_KM * c;
    }
}
