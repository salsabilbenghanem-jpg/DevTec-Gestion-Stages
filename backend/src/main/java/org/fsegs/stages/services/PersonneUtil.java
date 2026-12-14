package org.fsegs.stages.services;

import org.fsegs.stages.entities.Personne;

public final class PersonneUtil {
    private PersonneUtil() {}

    public static void appliquer(Personne p, String nom, String prenom, String adresse, String email, String telephone) {
        p.setNom(nom.trim());
        p.setPrenom(prenom.trim());
        p.setAdresse(videEnNull(adresse));
        p.setEmail(email.trim());
        p.setTelephone(videEnNull(telephone));
    }

    public static String videEnNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
