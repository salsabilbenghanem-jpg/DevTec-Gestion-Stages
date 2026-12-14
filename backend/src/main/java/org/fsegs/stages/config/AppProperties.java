package org.fsegs.stages.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "devtec")
public record AppProperties(Entreprise entreprise, Jwt jwt, Cors cors, Preselection preselection, Mail mail, boolean seed) {

    public record Entreprise(String nom, String adresse, String horaires, String lieu, String directeur) {}
    public record Jwt(String secret, long ttlMinutes) {}
    public record Cors(List<String> origins) {}
    public record Preselection(int seuil) {}
    public record Mail(String from) {}
}
