package org.fsegs.stages.entities;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

/** Informations personnelles communes (énoncé : nom, prénom, adresse, email, téléphone). */
@MappedSuperclass
@Getter @Setter
public abstract class Personne {
    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    @Column(name = "adresse", length = 255)
    private String adresse;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "telephone", length = 30)
    private String telephone;

    public String nomComplet() {
        return prenom + " " + nom;
    }
}
