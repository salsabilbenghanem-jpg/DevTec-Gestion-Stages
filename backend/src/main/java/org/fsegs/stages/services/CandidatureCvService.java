package org.fsegs.stages.services;

import lombok.RequiredArgsConstructor;
import org.fsegs.stages.dto.Dto.CandidatureRecue;
import org.fsegs.stages.dto.Dto.CandidatureRequest;
import org.fsegs.stages.entities.CandidatureCv;
import org.fsegs.stages.entities.ConventionStage;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.CandidatureCvRepository;
import org.fsegs.stages.repositories.CandidatureRepository;
import org.fsegs.stages.repositories.ConventionStageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Locale;

/** CV facultatif d'une candidature : dépôt (candidat), consultation (RH / mentor du projet). */
@Service
@RequiredArgsConstructor
@Transactional
public class CandidatureCvService {
    private static final long TAILLE_MAX = 5L * 1024 * 1024;

    private final CandidatureCvRepository cvRepo;
    private final CandidatureRepository candidatureRepo;
    private final ConventionStageRepository conventionRepo;
    private final CandidatureService candidatureService;

    public record CvInfo(boolean present, String nom) {}
    public record CvFichier(String nom, String typeMime, byte[] contenu) {}

    // ------------------------------------------------------------ dépôt (public)
    /** Dépose la candidature comme avant ; si un CV est joint, il est vérifié d'abord puis enregistré avec elle. */
    public CandidatureRecue soumettre(CandidatureRequest r, MultipartFile cv) {
        boolean joint = cv != null && !cv.isEmpty();
        byte[] contenu = null;
        String nom = null;
        String type = null;
        if (joint) {
            if (cv.getSize() > TAILLE_MAX) throw ApiException.badRequest("Le CV dépasse 5 Mo.");
            nom = nettoyerNom(cv.getOriginalFilename());
            String ext = nom.contains(".") ? nom.substring(nom.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
            try { contenu = cv.getBytes(); } catch (IOException e) { throw ApiException.badRequest("Le CV n'a pas pu être lu."); }
            type = typePour(ext, contenu);
        }
        CandidatureRecue recue = candidatureService.soumettre(r);
        if (joint) {
            CandidatureCv c = new CandidatureCv();
            c.setIdCandidature(recue.idCandidature());
            c.setNom(nom);
            c.setTypeMime(type);
            c.setContenu(contenu);
            c.setDateDepot(LocalDateTime.now());
            cvRepo.save(c);
        }
        return recue;
    }

    private static String nettoyerNom(String brut) {
        String n = brut == null ? "cv" : brut.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).trim();
        if (n.isEmpty()) n = "cv";
        return n.length() > 200 ? n.substring(n.length() - 200) : n;
    }

    /** Extension autorisée + vérification de la signature du fichier (pas seulement de son nom). */
    private static String typePour(String ext, byte[] b) {
        boolean pdf = b.length > 4 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F';
        boolean zip = b.length > 4 && b[0] == 'P' && b[1] == 'K' && b[2] == 3 && b[3] == 4;
        boolean ole = b.length > 4 && (b[0] & 0xFF) == 0xD0 && (b[1] & 0xFF) == 0xCF && (b[2] & 0xFF) == 0x11 && (b[3] & 0xFF) == 0xE0;
        if (ext.equals("pdf") && pdf) return "application/pdf";
        if (ext.equals("docx") && zip) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (ext.equals("doc") && ole) return "application/msword";
        throw ApiException.badRequest("Le CV doit être un fichier PDF, DOC ou DOCX valide.");
    }

    // ------------------------------------------------------------ consultation RH
    public CvInfo infoCandidature(Integer idCandidature) {
        verifierCandidature(idCandidature);
        return cvRepo.findMetaByIdCandidature(idCandidature)
                .map(m -> new CvInfo(true, m.getNom())).orElse(new CvInfo(false, null));
    }

    public CvFichier fichierCandidature(Integer idCandidature) {
        verifierCandidature(idCandidature);
        CandidatureCv c = cvRepo.findById(idCandidature).orElseThrow(() -> ApiException.notFound("Aucun CV pour cette candidature."));
        return new CvFichier(c.getNom(), c.getTypeMime(), c.getContenu());
    }

    private void verifierCandidature(Integer id) {
        if (!candidatureRepo.existsById(id)) throw ApiException.notFound("Candidature introuvable.");
    }

    // ------------------------------------------------------------ consultation mentor (ses stagiaires uniquement)
    public CvInfo infoStagiaire(String loginMentor, String numeroConvention) {
        return infoCandidature(candidatureDuStagiaire(loginMentor, numeroConvention));
    }

    public CvFichier fichierStagiaire(String loginMentor, String numeroConvention) {
        return fichierCandidature(candidatureDuStagiaire(loginMentor, numeroConvention));
    }

    private Integer candidatureDuStagiaire(String loginMentor, String numero) {
        ConventionStage cs = conventionRepo.findById(numero).orElseThrow(() -> ApiException.notFound("Stagiaire introuvable."));
        String login = cs.getCandidature().getProjetStage().getMentor().getCompte().getLogin();
        if (!login.equals(loginMentor)) throw ApiException.forbidden("Ce stagiaire n'est pas encadré par vous.");
        return cs.getCandidature().getIdCandidature();
    }
}
