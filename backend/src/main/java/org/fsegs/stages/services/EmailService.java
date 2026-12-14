package org.fsegs.stages.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.entities.Candidature;
import org.fsegs.stages.entities.ProjetStage;
import org.fsegs.stages.exception.ApiException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

/**
 * Envoi des emails de décision (acceptation / refus) via SMTP.
 * Aucun envoi n'est simulé : si le SMTP n'est pas configuré ou si l'envoi échoue, une {@link ApiException}
 * est levée pour que la décision ne soit jamais présentée comme réussie sans email réellement transmis.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {
    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties props;

    private String entreprise() {
        return props.entreprise() != null && props.entreprise().nom() != null ? props.entreprise().nom() : "DevTec";
    }

    /** @throws ApiException si l'email n'a pas pu être transmis au serveur SMTP. */
    public void envoyerAcceptation(Candidature c) {
        ProjetStage p = c.getProjetStage();
        String sujet = "Candidature retenue - " + p.getTitre();
        String corps = "Bonjour " + c.nomComplet() + ",\n\n"
                + "Nous avons le plaisir de vous informer que votre candidature au projet de stage « "
                + p.getTitre() + " » a été retenue.\n"
                + "Le stage se déroulera du " + p.getDateDebut().format(FR) + " au " + p.getDateFin().format(FR) + ".\n"
                + "Votre convention de stage vous sera remise en deux exemplaires, à signer le premier jour du stage "
                + "avec votre mentor, " + p.getMentor().nomComplet() + ".\n\n"
                + "Cordialement,\nLe service RH - " + entreprise();
        envoyer(c, sujet, corps);
    }

    /** @throws ApiException si l'email n'a pas pu être transmis au serveur SMTP. */
    public void envoyerRefus(Candidature c) {
        ProjetStage p = c.getProjetStage();
        String sujet = "Candidature non retenue - " + p.getTitre();
        String corps = "Bonjour " + c.nomComplet() + ",\n\n"
                + "Nous vous remercions de l'intérêt que vous portez à notre société et du temps consacré à votre "
                + "candidature au projet de stage « " + p.getTitre() + " ».\n"
                + "Après examen des dossiers, nous sommes au regret de vous informer que votre candidature n'a "
                + "pas été retenue.\n"
                + "Nous vous souhaitons plein succès dans vos recherches et dans la suite de votre parcours.\n\n"
                + "Cordialement,\nLe service RH - " + entreprise();
        envoyer(c, sujet, corps);
    }

    private void envoyer(Candidature c, String sujet, String corps) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.error("Email non envoyé à {} : SMTP non configuré (spring.mail.host).", c.getEmail());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email non envoyé : le serveur SMTP n'est pas configuré (spring.mail.host). "
                            + "La décision n'a pas été enregistrée.");
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (props.mail() != null && props.mail().from() != null) message.setFrom(props.mail().from());
            message.setTo(c.getEmail());
            message.setSubject(sujet);
            message.setText(corps);
            sender.send(message);
            log.info("Email « {} » envoyé à {}", sujet, c.getEmail());
        } catch (Exception e) {
            log.error("Échec d'envoi de l'email à {} : {}", c.getEmail(), e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Email non envoyé à " + c.getEmail() + " (échec SMTP : " + e.getMessage()
                            + "). La décision n'a pas été enregistrée.");
        }
    }
}
