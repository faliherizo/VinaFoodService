package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.redaction.adaptateur.RedactionNotificationMessagesAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** Courriel bilingue générique (CA-2) : lien absolu vers la vue, aucune donnée de l'événement, apostrophes rendues. */
class RedactionNotificationTest {

    private final RedactionNotificationMessagesAdaptateur redaction = new RedactionNotificationMessagesAdaptateur(messages(),
            new ProprietesNotification("https://vinafood.exemple.test/", "vinafood@exemple.ca", false, Duration.ofMinutes(1)));

    @Test
    void doitRedigerUnCourrielBilingueAvecLeLienDeLaVue() {
        // Act
        CourrielVue courriel = redaction.rediger("MESSAGE_EN_EXCEPTION", "/administration/integration", "echanges@exemple.ca");

        // Assert
        assertThat(courriel.destinataire()).isEqualTo("echanges@exemple.ca");
        assertThat(courriel.sujet()).isEqualTo("VinaFoodService — message d'interface en exception / VinaFoodService — interface message in exception");
        assertThat(courriel.corps()).contains("https://vinafood.exemple.test/administration/integration").contains("Un message d'interface")
                .contains("An interface message").doesNotContain("{0}").doesNotContain("''");
    }

    @Test
    void doitRedigerLAlertePorteurSansRenseignementPersonnel() {
        // Act
        CourrielVue courriel = redaction.rediger("ALERTE_PORTEUR", "/alertes", "vinafood@exemple.ca");

        // Assert
        assertThat(courriel.sujet()).isEqualTo("VinaFoodService — nouvelle alerte de porteur / VinaFoodService — new carrier alert");
        assertThat(courriel.corps()).contains("https://vinafood.exemple.test/alertes").contains("aucun renseignement personnel")
                .contains("no personal information");
    }

    @Test
    void doitRedigerLAvisAuResidentSansRienDeLaDemande() {
        // Act
        CourrielVue courriel = redaction.rediger("DEMANDE_TRAITEUR", "/resident/traiteur", "resident@exemple.ca");

        // Assert
        assertThat(courriel.sujet()).isEqualTo("VinaFoodService — votre demande de traiteur a changé d'état / VinaFoodService — your "
                + "catering request has changed status");
        assertThat(courriel.corps()).contains("https://vinafood.exemple.test/resident/traiteur").contains("L'état de votre demande")
                .contains("« Mes demandes »").contains("aucun détail de la demande").contains("no request details")
                .doesNotContain("{0}").doesNotContain("''");
    }

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }
}
