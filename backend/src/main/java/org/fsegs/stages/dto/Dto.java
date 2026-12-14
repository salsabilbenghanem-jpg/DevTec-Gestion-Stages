package org.fsegs.stages.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.fsegs.stages.enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Contrat JSON de l'API (records immuables). */
public final class Dto {
    private Dto() {}

    // ---------- Authentification / profil ----------
    /** espace : espace de connexion choisi (ADMIN, RH ou MENTOR) ; facultatif pour rester compatible. */
    public record LoginRequest(@NotBlank String login, @NotBlank String mdp, Role espace) {}
    public record LoginResponse(String token, LocalDateTime expiresAt, String login, Role role, String nom, String prenom) {}
    public record ProfilDto(String login, Role role, String nom, String prenom, String adresse, String email,
                            String telephone, String specialite) {}
    public record PersonneRequest(
            @NotBlank @Size(max = 100) String nom,
            @NotBlank @Size(max = 100) String prenom,
            @Size(max = 255) String adresse,
            @NotBlank @Email @Size(max = 150) String email,
            @Size(max = 30) String telephone) {}
    public record ProfilRequest(@Valid @NotNull PersonneRequest personne, @Size(max = 100) String specialite) {}
    public record MotDePasseRequest(@NotBlank String ancien, @NotBlank @Size(min = 8, max = 100) String nouveau) {}

    // ---------- Références ----------
    public record NiveauDto(Integer id, String niveau) {}
    public record CompetenceDto(Integer id, String libelle, long nbProjets, long nbCandidatures) {}
    public record CompetenceRequest(@NotBlank @Size(max = 100) String libelle) {}
    public record ReferencesDto(List<NiveauDto> niveaux, List<CompetenceDto> competences) {}
    public record StatsPubliquesDto(long projetsOuverts, long mentors, long competences) {}

    // ---------- Projets ----------
    public record MentorMini(Integer id, String nom, String prenom, String specialite) {}
    public record CompetenceRequiseDto(Integer id, String libelle, Integer poids) {}
    public record TacheDto(Integer id, String libelle) {}
    public record ProjetDto(Integer id, String titre, LocalDate dateDebut, LocalDate dateFin, long dureeMois,
                            LocalDate dateLimiteCandidature, Integer moisRecrutement, Integer anneeRecrutement,
                            boolean publie, boolean ouvert, String objectifs, MentorMini mentor,
                            List<NiveauDto> niveaux, List<CompetenceRequiseDto> competences, List<TacheDto> taches,
                            long nbCandidatures, long nbRetenues) {}

    public record CompetenceReq(@NotNull Integer idCompetence, @NotNull @Min(1) @Max(5) Integer poids) {}
    public record TacheReq(Integer id, @NotBlank @Size(max = 200) String libelle) {}
    public record ProjetRequest(
            @NotBlank @Size(max = 150) String titre,
            @NotNull LocalDate dateDebut,
            @NotNull LocalDate dateFin,
            @NotNull LocalDate dateLimiteCandidature,
            @NotNull Integer moisRecrutement,
            @NotNull Integer anneeRecrutement,
            @NotBlank String objectifs,
            @NotNull Integer idMentor,
            @NotEmpty List<Integer> niveauxIds,
            @NotEmpty @Valid List<CompetenceReq> competences,
            @NotEmpty @Valid List<TacheReq> taches,
            Boolean publie) {}
    public record PublicationRequest(@NotNull Boolean publie) {}
    public record PreselectionRequest(Integer seuil) {}
    public record PreselectionResult(int retenues, int seuil, int echecsEmail) {}

    // ---------- Candidatures ----------
    public record CompetenceMatch(Integer id, String libelle, Integer poids, boolean acquise) {}
    public record CandidatureDto(Integer id, String nom, String prenom, String adresse, String email, String telephone,
                                 LocalDate dateCandidature, StatutCandidature statut, Integer score,
                                 boolean niveauCompatible, boolean recommandee, NiveauDto niveau,
                                 Integer idProjet, String titreProjet, LocalDate dateLimite,
                                 List<CompetenceMatch> requises, List<String> autresCompetences,
                                 int acquises, int totalRequises, boolean emailEnvoye,
                                 LocalDateTime dateEmailAcceptation, String numeroConvention) {}
    public record CandidatureRequest(
            @NotNull Integer idProjet,
            @NotBlank @Size(max = 100) String nom,
            @NotBlank @Size(max = 100) String prenom,
            @Size(max = 255) String adresse,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 30) String telephone,
            @NotNull Integer idNiveau,
            @NotEmpty List<Integer> competencesIds) {}
    public record CandidatureRecue(Integer idCandidature, String reference, String titreProjet, String email) {}
    public record StatutRequest(@NotNull StatutCandidature statut) {}

    // ---------- Conventions ----------
    public record EntrepriseDto(String nom, String adresse, String horaires, String lieu, String directeur) {}
    public record StagiaireDto(String nom, String prenom, String adresse, String email, String telephone, String niveau) {}
    public record ProjetResume(Integer id, String titre, String objectifs, LocalDate dateDebut, LocalDate dateFin, long dureeMois) {}
    public record MentorDto(Integer id, Integer idCompte, String nom, String prenom, String adresse, String email,
                            String telephone, String specialite, String login, List<String> projets) {}
    public record AvancementDto(Integer id, Integer idTache, String libelle, StatutTache statut, LocalDateTime dateMaj) {}
    public record ConventionDto(String numero, LocalDate dateCreation, StatutConvention statut,
                                LocalDate dateSignatureDG, LocalDate dateSignatureParties,
                                EntrepriseDto entreprise, StagiaireDto stagiaire, ProjetResume projet, MentorDto mentor,
                                List<AvancementDto> avancements, int pourcentage, Integer idCandidature) {}
    public record ConventionRequest(@NotNull Integer idCandidature) {}

    // ---------- Espace mentor ----------
    public record SuiviStagiaireDto(String numeroConvention, StatutConvention statutConvention, String nom, String prenom,
                                    String email, String telephone, String niveau, Integer idProjet, String titreProjet,
                                    LocalDate dateDebut, LocalDate dateFin, int pourcentage, int tempsEcoulePct,
                                    boolean enRetard, int nbEvaluations, Double derniereNote, int semaineCourante,
                                    boolean evaluationSemaineFaite, List<AvancementDto> taches) {}
    public record EspaceMentorDto(MentorDto mentor, List<ProjetDto> projets, List<SuiviStagiaireDto> stagiaires) {}
    public record AvancementRequest(@NotNull StatutTache statut) {}
    public record TacheRequest(@NotBlank @Size(max = 200) String libelle) {}
    /** Option de la liste déroulante des tâches ; predefinie = vient du catalogue, sinon déjà utilisée dans un projet. */
    public record ModeleTacheDto(String libelle, boolean predefinie) {}
    public record FinProche(String numeroConvention, String prenom, String nom, LocalDate dateFin, long joursRestants) {}
    public record StagiaireDetailDto(SuiviStagiaireDto suivi, String adresse, List<EvaluationDto> evaluations) {}
    public record MentorDashboardDto(MentorDto mentor, long nbProjets, long nbStagiaires, long nbStagiairesActifs,
                                     int avancementMoyen, long tachesAFaire, long tachesEnCours, long tachesTerminees,
                                     long nbEvaluations, long evaluationsAFaire, Double noteMoyenne, long conventionsASigner,
                                     List<SuiviStagiaireDto> aSurveiller, List<SuiviStagiaireDto> stagiaires,
                                     List<EvaluationDto> dernieresEvaluations, List<FinProche> finsProches) {}

    // ---------- Évaluations ----------
    public record EvaluationDto(Integer id, String numeroConvention, String nomStagiaire, String prenomStagiaire,
                                String titreProjet, TypeEvaluation type, Integer numeroSemaine, LocalDate dateEvaluation,
                                int noteTechnique, int noteAutonomie, int noteCommunication, int notePonctualite,
                                double noteGlobale, String commentaire, String pointsForts, String axesAmelioration) {}
    public record EvaluationRequest(
            @NotNull TypeEvaluation type,
            @Min(1) @Max(60) Integer numeroSemaine,
            @NotNull @Min(1) @Max(5) Integer noteTechnique,
            @NotNull @Min(1) @Max(5) Integer noteAutonomie,
            @NotNull @Min(1) @Max(5) Integer noteCommunication,
            @NotNull @Min(1) @Max(5) Integer notePonctualite,
            @NotBlank @Size(max = 2000) String commentaire,
            @Size(max = 1000) String pointsForts,
            @Size(max = 1000) String axesAmelioration,
            LocalDate dateEvaluation) {}

    // ---------- Comptes (administrateur) ----------
    public record CompteDto(Integer id, String login, Role role, boolean actif, String nom, String prenom,
                            String adresse, String email, String telephone, String specialite) {}
    public record CompteRequest(
            @NotBlank @Size(min = 3, max = 50) String login,
            @Size(min = 8, max = 100) String mdp,
            @NotNull Role role,
            Boolean actif,
            @NotBlank @Size(max = 100) String nom,
            @NotBlank @Size(max = 100) String prenom,
            @Size(max = 255) String adresse,
            @NotBlank @Email @Size(max = 150) String email,
            @Size(max = 30) String telephone,
            @Size(max = 100) String specialite) {}
    public record ResetMdpRequest(@NotBlank @Size(min = 8, max = 100) String mdp) {}

    // ---------- Tableau de bord ----------
    public record ProjetStat(Integer id, String titre, long candidatures, long retenues) {}
    public record EcheanceDto(Integer id, String titre, LocalDate dateLimite, long joursRestants) {}
    public record DashboardDto(long projets, long projetsOuverts, long candidatures, long enExamen, long retenues,
                               long refusees, long conventions, long conventionsActives, long mentors,
                               long aExaminer, long retenuesSansConvention, long conventionsASigner,
                               long projetsNonPublies, Map<String, Long> parNiveau, List<ProjetStat> parProjet,
                               List<CandidatureDto> dernieres, List<EcheanceDto> echeances) {}
}
