package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.redaction.adaptateur.RedactionNotificationMessagesAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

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
    void doitRedigerLaNouvelleAlerteSansRenseignementPersonnelNiVocabulaireDeSante() {
        // Act
        CourrielVue courriel = redaction.rediger("ALERTE_PORTEUR", "/alertes", "vinafood@exemple.ca");

        // Assert
        assertThat(courriel.sujet()).isEqualTo("VinaFoodService — nouvelle alerte / VinaFoodService — new alert");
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

    @Test
    void doitRedigerLeResumeDesAvisEnFrancaisSeulementSansDetailDesAlertes() {
        // Act
        CourrielVue francais = redaction.rediger("AVIS_ALERTES", "/alertes#mes-avis", "chef@exemple.ca", Optional.of("fr-CA"));

        // Assert
        assertThat(francais.sujet()).isEqualTo("VinaFoodService — vous avez de nouveaux avis d'alertes");
        assertThat(francais.corps()).contains("https://vinafood.exemple.test/alertes#mes-avis").contains("« Mes avis »")
                .contains("retirer ce consentement").contains("aucun détail des alertes").doesNotContain("Review them")
                .doesNotContain("{0}").doesNotContain("''");
    }

    @Test
    void doitRedigerLeResumeDesAvisEnAnglaisSeulement() {
        // Act
        CourrielVue anglais = redaction.rediger("AVIS_ALERTES", "/alertes#mes-avis", "chef@exemple.ca", Optional.of("en-CA"));

        // Assert
        assertThat(anglais.sujet()).isEqualTo("VinaFoodService — you have new alert notices");
        assertThat(anglais.corps()).contains("“My notices”").contains("no alert details").doesNotContain("Consultez");
    }

    @Test
    void doitRedigerBilingueSansLangueOuDansUneLangueInconnue() {
        // Act
        List<CourrielVue> courriels = Stream.of(Optional.<String>empty(), Optional.of("es-MX"))
                .map(langue -> redaction.rediger("AVIS_ALERTES", "/alertes#mes-avis", "chef@exemple.ca", langue)).toList();

        // Assert
        assertThat(courriels.getFirst().sujet()).isEqualTo("VinaFoodService — vous avez de nouveaux avis d'alertes / VinaFoodService — "
                + "you have new alert notices");
        assertThat(courriels.getLast()).isEqualTo(courriels.getFirst());
    }

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }
}
