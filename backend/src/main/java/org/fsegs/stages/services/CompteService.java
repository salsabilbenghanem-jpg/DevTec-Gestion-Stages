package org.fsegs.stages.services;

import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.*;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;
import java.util.stream.Collectors;

/** Administrateur : création et gestion des comptes, attribution des rôles. */
@Service
@RequiredArgsConstructor
@Transactional
public class CompteService {
    private final CompteRepository compteRepo;
    private final AgentRHRepository agentRepo;
    private final MentorRepository mentorRepo;
    private final AdministrateurRepository adminRepo;
    private final ProjetStageRepository projetRepo;
    private final ProfilService profilService;
    private final PasswordEncoder encoder;

    public List<CompteDto> lister() {
        Map<Integer, Personne> profils = new HashMap<>();
        agentRepo.findAll().forEach(a -> profils.put(a.getCompte().getIdCompte(), a));
        adminRepo.findAll().forEach(a -> profils.put(a.getCompte().getIdCompte(), a));
        mentorRepo.findAll().forEach(m -> profils.put(m.getCompte().getIdCompte(), m));
        return compteRepo.findAll().stream()
                .sorted(Comparator.comparing(Compte::getLogin))
                .map(c -> versDto(c, profils.get(c.getIdCompte())))
                .toList();
    }

    private CompteDto versDto(Compte c, Personne p) {
        if (p == null) return new CompteDto(c.getIdCompte(), c.getLogin(), c.getRole(), c.isActif(), "", "", null, "", null, null);
        return new CompteDto(c.getIdCompte(), c.getLogin(), c.getRole(), c.isActif(), p.getNom(), p.getPrenom(),
                p.getAdresse(), p.getEmail(), p.getTelephone(), profilService.specialiteDe(p));
    }

    private CompteDto versDto(Compte c) {
        return versDto(c, profilService.personneDe(c));
    }

    public CompteDto creer(CompteRequest r) {
        if (r.mdp() == null || r.mdp().isBlank()) throw ApiException.badRequest("Le mot de passe est obligatoire pour créer un compte.");
        verifierSpecialite(r);
        String login = r.login().trim();
        if (compteRepo.existsByLoginIgnoreCase(login)) throw ApiException.conflict("Ce login est déjà utilisé.");
        Compte c = new Compte();
        c.setLogin(login);
        c.setMdp(encoder.encode(r.mdp()));
        c.setRole(r.role());
        c.setActif(r.actif() == null || r.actif());
        c = compteRepo.save(c);
        creerProfil(c, r);
        return versDto(c);
    }

    public CompteDto modifier(Integer id, CompteRequest r, String loginCourant) {
        Compte c = compteRepo.findById(id).orElseThrow(() -> ApiException.notFound("Compte introuvable."));
        String login = r.login().trim();
        if (!c.getLogin().equalsIgnoreCase(login) && compteRepo.existsByLoginIgnoreCase(login)) {
            throw ApiException.conflict("Ce login est déjà utilisé.");
        }
        boolean actif = r.actif() == null || r.actif();
        boolean roleChange = c.getRole() != r.role();
        boolean estDernierAdmin = c.getRole() == Role.ADMIN && c.isActif() && compteRepo.countByRoleAndActifTrue(Role.ADMIN) <= 1;
        if (estDernierAdmin && (roleChange || !actif)) {
            throw ApiException.badRequest("Il doit rester au moins un administrateur actif.");
        }
        if (c.getLogin().equals(loginCourant) && (!actif || roleChange)) {
            throw ApiException.badRequest("Vous ne pouvez pas désactiver votre propre compte ni changer votre propre rôle.");
        }
        verifierSpecialite(r);
        Personne ancien = profilService.personneDe(c);
        if (roleChange) {
            if (ancien instanceof Mentor m && projetRepo.existsByMentor_IdMentor(m.getIdMentor())) {
                throw ApiException.conflict("Ce mentor encadre des projets : son rôle ne peut pas changer.");
            }
            supprimerProfil(ancien);
            c.setRole(r.role());
            creerProfil(c, r);
        } else {
            PersonneUtil.appliquer(ancien, r.nom(), r.prenom(), r.adresse(), r.email(), r.telephone());
            if (ancien instanceof Mentor m) m.setSpecialite(r.specialite().trim());
        }
        c.setLogin(login);
        c.setActif(actif);
        if (r.mdp() != null && !r.mdp().isBlank()) c.setMdp(encoder.encode(r.mdp()));
        return versDto(c);
    }

    public void reinitialiserMotDePasse(Integer id, String mdp) {
        Compte c = compteRepo.findById(id).orElseThrow(() -> ApiException.notFound("Compte introuvable."));
        c.setMdp(encoder.encode(mdp));
    }

    public void supprimer(Integer id, String loginCourant) {
        Compte c = compteRepo.findById(id).orElseThrow(() -> ApiException.notFound("Compte introuvable."));
        if (c.getLogin().equals(loginCourant)) throw ApiException.badRequest("Vous ne pouvez pas supprimer votre propre compte.");
        if (c.getRole() == Role.ADMIN && c.isActif() && compteRepo.countByRoleAndActifTrue(Role.ADMIN) <= 1) {
            throw ApiException.badRequest("Il doit rester au moins un administrateur actif.");
        }
        Personne p = profilService.personneDe(c);
        if (p instanceof Mentor m && projetRepo.existsByMentor_IdMentor(m.getIdMentor())) {
            throw ApiException.conflict("Ce mentor encadre des projets : désactivez le compte plutôt que de le supprimer.");
        }
        supprimerProfil(p);
        compteRepo.delete(c);
    }

    private void verifierSpecialite(CompteRequest r) {
        if (r.role() == Role.MENTOR && (r.specialite() == null || r.specialite().isBlank())) {
            throw ApiException.badRequest("La spécialité est obligatoire pour un mentor.");
        }
    }

    private void creerProfil(Compte c, CompteRequest r) {
        switch (r.role()) {
            case ADMIN -> {
                Administrateur a = new Administrateur();
                PersonneUtil.appliquer(a, r.nom(), r.prenom(), r.adresse(), r.email(), r.telephone());
                a.setCompte(c);
                adminRepo.save(a);
            }
            case RH -> {
                AgentRH a = new AgentRH();
                PersonneUtil.appliquer(a, r.nom(), r.prenom(), r.adresse(), r.email(), r.telephone());
                a.setCompte(c);
                agentRepo.save(a);
            }
            case MENTOR -> {
                Mentor m = new Mentor();
                PersonneUtil.appliquer(m, r.nom(), r.prenom(), r.adresse(), r.email(), r.telephone());
                m.setSpecialite(r.specialite().trim());
                m.setCompte(c);
                mentorRepo.save(m);
            }
        }
    }

    private void supprimerProfil(Personne p) {
        if (p instanceof Administrateur a) adminRepo.delete(a);
        else if (p instanceof AgentRH a) agentRepo.delete(a);
        else if (p instanceof Mentor m) mentorRepo.delete(m);
    }
}
