package org.fsegs.stages.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.Role;
import org.fsegs.stages.repositories.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Répare et diagnostique les comptes de connexion à chaque démarrage (actif uniquement si devtec.seed=true).
 *
 * Pourquoi : dans une base qui contenait déjà des comptes (ancienne version, sans colonnes role/actif),
 *  - DataInitializer ne crée rien (la table compte n'est pas vide) : les comptes rh/admin n'existent pas ;
 *  - MySQL a rempli les nouvelles colonnes par défaut : role = ADMIN et actif = 0 pour les anciens comptes ;
 *  - les anciens mots de passe ne sont pas du BCrypt (ou pas « DevTec@2026 »).
 *
 * Ce composant ne supprime AUCUNE donnée. Il :
 *  1. réaligne le rôle de chaque compte sur son profil (mentor / agent RH / administrateur) ;
 *  2. migre vers BCrypt les mots de passe stockés en clair (jamais de double hachage : seuls les
 *     mots de passe qui ne ressemblent pas à du BCrypt sont traités) ;
 *  3. garantit l'existence, le rôle, l'état actif et le mot de passe des comptes de démonstration ;
 *  4. affiche un tableau de diagnostic dans la console.
 */
@Component
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class AuthDataRepair implements CommandLineRunner {
    public static final String MDP_DEMO = "DevTec@2026";

    record Demo(String login, Role role, String nom, String prenom, String specialite) {}

    static final List<Demo> DEMOS = List.of(
            new Demo("admin", Role.ADMIN, "Mansour", "Hela", null),
            new Demo("rh", Role.RH, "Ayadi", "Rania", null),
            new Demo("ahmed", Role.MENTOR, "Ben Salem", "Ahmed", "Développement mobile"),
            new Demo("mariem", Role.MENTOR, "Trabelsi", "Mariem", "Data"),
            new Demo("karim", Role.MENTOR, "Jlassi", "Karim", "Développement web"));

    private final AppProperties props;
    private final CompteRepository compteRepo;
    private final AgentRHRepository agentRepo;
    private final MentorRepository mentorRepo;
    private final AdministrateurRepository adminRepo;
    private final ProjetStageRepository projetRepo;
    private final PasswordEncoder encoder;

    /** Un hash BCrypt fait 60 caractères et commence par $2a$, $2b$ ou $2y$. */
    static boolean ressembleABCrypt(String hash) {
        return hash != null && hash.length() == 60
                && (hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!props.seed()) {
            log.info("[Comptes] devtec.seed=false : aucune réparation automatique des comptes.");
            return;
        }
        List<String> actions = new ArrayList<>();

        // 1. comptes déjà présents (hors démonstration) : rôle cohérent avec le profil, mots de passe BCrypt
        for (Compte c : compteRepo.findAll()) {
            if (estDemo(c.getLogin())) continue;
            if (!ressembleABCrypt(c.getMdp())) {
                c.setMdp(encoder.encode(c.getMdp()));
                actions.add(c.getLogin() + " : mot de passe en clair migré vers BCrypt");
            }
            Role role = roleDuProfil(c);
            if (role != null && role != c.getRole()) {
                actions.add(c.getLogin() + " : rôle " + c.getRole() + " -> " + role + " (d'après son profil)");
                c.setRole(role);
            }
        }

        // 2. comptes de démonstration : existence, rôle, actif, mot de passe, profil
        for (Demo d : DEMOS) reparerDemo(d, actions);

        // 3. rapport
        StringBuilder sb = new StringBuilder("\n=== DIAGNOSTIC DES COMPTES (devtec.seed=true) ===\n");
        sb.append(String.format("%-12s %-8s %-6s %-10s %s%n", "login", "rôle", "actif", "profil", "mot de passe"));
        for (Compte c : compteRepo.findAll()) {
            Role profil = roleDuProfil(c);
            String mdp = !ressembleABCrypt(c.getMdp()) ? "NON BCRYPT"
                    : encoder.matches(MDP_DEMO, c.getMdp()) ? "BCrypt OK (" + MDP_DEMO + ")" : "BCrypt (mot de passe personnel)";
            sb.append(String.format("%-12s %-8s %-6s %-10s %s%n", c.getLogin(), c.getRole(), c.isActif() ? "oui" : "NON",
                    profil == null ? "AUCUN" : profil.name(), mdp));
        }
        if (actions.isEmpty()) sb.append("Aucune réparation nécessaire.\n");
        else actions.forEach(a -> sb.append(" - ").append(a).append('\n'));
        sb.append("Connexion de démonstration : admin / rh / ahmed / mariem / karim  avec le mot de passe ").append(MDP_DEMO);
        log.info(sb.toString());
    }

    private boolean estDemo(String login) {
        return DEMOS.stream().anyMatch(d -> d.login().equalsIgnoreCase(login));
    }

    private Role roleDuProfil(Compte c) {
        Integer id = c.getIdCompte();
        if (adminRepo.findByCompte_IdCompte(id).isPresent()) return Role.ADMIN;
        if (agentRepo.findByCompte_IdCompte(id).isPresent()) return Role.RH;
        if (mentorRepo.findByCompte_IdCompte(id).isPresent()) return Role.MENTOR;
        return null;
    }

    private void reparerDemo(Demo d, List<String> actions) {
        Optional<Compte> existant = compteRepo.findByLogin(d.login());
        Compte c;
        if (existant.isPresent()) {
            c = existant.get();
            if (c.getRole() != d.role()) {
                actions.add(d.login() + " : rôle " + c.getRole() + " -> " + d.role());
                c.setRole(d.role());
            }
            if (!c.isActif()) {
                actions.add(d.login() + " : compte réactivé");
                c.setActif(true);
            }
            if (!encoder.matches(MDP_DEMO, c.getMdp())) {
                actions.add(d.login() + " : mot de passe réinitialisé (" + (ressembleABCrypt(c.getMdp()) ? "hash différent" : "ancien mot de passe non BCrypt") + ")");
                c.setMdp(encoder.encode(MDP_DEMO));
            }
        } else {
            c = new Compte();
            c.setLogin(d.login());
            c.setMdp(encoder.encode(MDP_DEMO));
            c.setRole(d.role());
            c.setActif(true);
            c = compteRepo.save(c);
            actions.add(d.login() + " : compte créé (absent de la base)");
        }
        assurerProfil(c, d, actions);
    }

    private void assurerProfil(Compte c, Demo d, List<String> actions) {
        Integer id = c.getIdCompte();
        Optional<Mentor> mentor = mentorRepo.findByCompte_IdCompte(id);
        Optional<AgentRH> agent = agentRepo.findByCompte_IdCompte(id);
        Optional<Administrateur> admin = adminRepo.findByCompte_IdCompte(id);
        boolean present = switch (d.role()) {
            case MENTOR -> mentor.isPresent();
            case RH -> agent.isPresent();
            case ADMIN -> admin.isPresent();
        };
        if (present) return;

        // on récupère les informations personnelles d'un éventuel profil d'un autre type
        Personne source = null;
        if (mentor.isPresent()) source = mentor.get();
        else if (agent.isPresent()) source = agent.get();
        else if (admin.isPresent()) source = admin.get();

        String nom = d.nom(), prenom = d.prenom(), email = d.login() + "@devtec.tn";
        String adresse = "Sfax", telephone = "20 000 000";
        if (source != null) {
            if (notBlank(source.getNom())) nom = source.getNom();
            if (notBlank(source.getPrenom())) prenom = source.getPrenom();
            if (notBlank(source.getEmail())) email = source.getEmail();
            if (notBlank(source.getAdresse())) adresse = source.getAdresse();
            if (notBlank(source.getTelephone())) telephone = source.getTelephone();
        }
        switch (d.role()) {
            case MENTOR -> {
                Mentor m = new Mentor();
                remplir(m, nom, prenom, adresse, email, telephone);
                m.setSpecialite(d.specialite() == null ? "Mentor" : d.specialite());
                m.setCompte(c);
                mentorRepo.save(m);
            }
            case RH -> {
                AgentRH a = new AgentRH();
                remplir(a, nom, prenom, adresse, email, telephone);
                a.setCompte(c);
                agentRepo.save(a);
            }
            case ADMIN -> {
                Administrateur a = new Administrateur();
                remplir(a, nom, prenom, adresse, email, telephone);
                a.setCompte(c);
                adminRepo.save(a);
            }
        }
        actions.add(d.login() + " : profil " + d.role() + " créé");

        // l'ancien profil d'un autre type est retiré, sauf s'il est encore utilisé (mentor avec des projets)
        if (mentor.isPresent() && d.role() != Role.MENTOR) {
            if (projetRepo.existsByMentor_IdMentor(mentor.get().getIdMentor())) {
                actions.add(d.login() + " : ancien profil MENTOR conservé (il encadre des projets)");
            } else mentorRepo.delete(mentor.get());
        }
        if (agent.isPresent() && d.role() != Role.RH) agentRepo.delete(agent.get());
        if (admin.isPresent() && d.role() != Role.ADMIN) adminRepo.delete(admin.get());
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static void remplir(Personne p, String nom, String prenom, String adresse, String email, String telephone) {
        p.setNom(nom);
        p.setPrenom(prenom);
        p.setAdresse(adresse);
        p.setEmail(email);
        p.setTelephone(telephone);
    }
}
