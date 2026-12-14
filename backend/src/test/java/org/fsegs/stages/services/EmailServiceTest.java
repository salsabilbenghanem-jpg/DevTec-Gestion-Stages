package org.fsegs.stages.services;

import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailServiceTest {
    private JavaMailSender sender;
    private ObjectProvider<JavaMailSender> provider;
    private Candidature candidat;
    private final AppProperties props = new AppProperties(null, null, null, null, new AppProperties.Mail("no-reply@devtec.tn"), false);

    @SuppressWarnings("unchecked")
    @BeforeEach
    void init() {
        sender = mock(JavaMailSender.class);
        provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        Mentor m = new Mentor(); m.setNom("Ben Ali"); m.setPrenom("Ahmed");
        ProjetStage p = new ProjetStage();
        p.setTitre("Application mobile"); p.setMentor(m);
        p.setDateDebut(LocalDate.of(2027, 2, 1)); p.setDateFin(LocalDate.of(2027, 5, 1));
        candidat = new Candidature();
        candidat.setNom("Salah"); candidat.setPrenom("Sirine"); candidat.setEmail("sirine@mail.tn");
        candidat.setProjetStage(p);
    }

    @Test
    @DisplayName("Acceptation : un message SMTP est réellement transmis au candidat")
    void acceptationEnvoyee() {
        new EmailService(provider, props).envoyerAcceptation(candidat);
        ArgumentCaptor<SimpleMailMessage> c = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(c.capture());
        assertThat(c.getValue().getTo()).containsExactly("sirine@mail.tn");
        assertThat(c.getValue().getSubject()).contains("retenue");
        assertThat(c.getValue().getFrom()).isEqualTo("no-reply@devtec.tn");
    }

    @Test
    @DisplayName("Refus : un message SMTP est réellement transmis au candidat")
    void refusEnvoye() {
        new EmailService(provider, props).envoyerRefus(candidat);
        ArgumentCaptor<SimpleMailMessage> c = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(c.capture());
        assertThat(c.getValue().getTo()).containsExactly("sirine@mail.tn");
        assertThat(c.getValue().getSubject()).contains("non retenue");
    }

    @Test
    @DisplayName("Échec SMTP : une ApiException est levée (pas de faux succès)")
    void echecSmtp() {
        doThrow(new MailSendException("connexion refusée")).when(sender).send(any(SimpleMailMessage.class));
        assertThatThrownBy(() -> new EmailService(provider, props).envoyerAcceptation(candidat))
                .isInstanceOf(ApiException.class).hasMessageContaining("Email non envoyé");
        assertThatThrownBy(() -> new EmailService(provider, props).envoyerRefus(candidat))
                .isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("SMTP non configuré : erreur explicite, pas d'email simulé")
    void smtpAbsent() {
        when(provider.getIfAvailable()).thenReturn(null);
        assertThatThrownBy(() -> new EmailService(provider, props).envoyerRefus(candidat))
                .isInstanceOf(ApiException.class).hasMessageContaining("SMTP");
    }

}
