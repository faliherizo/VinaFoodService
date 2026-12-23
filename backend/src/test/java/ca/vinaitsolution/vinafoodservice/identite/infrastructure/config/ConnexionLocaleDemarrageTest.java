package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.courriel.adaptateur.EnvoiLienReinitialisationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Démarrage hors développement (adresse publique exigée) et échec d'envoi du lien consigné sans renseignement personnel. */
class ConnexionLocaleDemarrageTest {

    private static final ExpediteurCourriel NON_CONFIGURE = courriel -> ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE;

    private static ConfigurationConnexionLocale configuration() {
        Horloge horloge = new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.EPOCH;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.EPOCH;
            }
        };
        CodesLocataires codes = new CodesLocataires() {
            @Override
            public Optional<LocataireId> actifParCode(String code) {
                return Optional.empty();
            }

            @Override
            public Optional<String> codeDe(LocataireId locataire) {
                return Optional.empty();
            }
        };
        return new ConfigurationConnexionLocale(horloge, codes, new TransactionTemplate());
    }

    @Test
    void doitRefuserDeDemarrerSansAdressePubliqueHorsDuDeveloppement() {
        // Arrange
        ConfigurationConnexionLocale configuration = configuration();
        MockEnvironment production = new MockEnvironment();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> configuration.envoiLienReinitialisation(NON_CONFIGURE, new StaticMessageSource(),
                ProprietesConnexionLocale.avecAdresse(""), production));
    }

    @Test
    void doitDemarrerSansAdressePubliqueEnDeveloppement() {
        // Arrange
        ConfigurationConnexionLocale configuration = configuration();
        MockEnvironment developpement = new MockEnvironment();
        developpement.setActiveProfiles("local");

        // Act
        Object envoi = configuration.envoiLienReinitialisation(NON_CONFIGURE, new StaticMessageSource(), ProprietesConnexionLocale.avecAdresse(""),
                developpement);

        // Assert
        assertThat(envoi).isInstanceOf(EnvoiLienReinitialisationAdaptateur.class);
    }

    @Test
    void doitDemarrerHorsDuDeveloppementAvecUneAdressePublique() {
        // Arrange
        ConfigurationConnexionLocale configuration = configuration();
        MockEnvironment production = new MockEnvironment();

        // Act
        Object envoi = configuration.envoiLienReinitialisation(NON_CONFIGURE, new StaticMessageSource(),
                ProprietesConnexionLocale.avecAdresse("https://vinafood.example"), production);

        // Assert
        assertThat(envoi).isInstanceOf(EnvoiLienReinitialisationAdaptateur.class);
    }

    @Test
    void doitConsignerUnEnvoiEchoueSansAdresseNiJeton() {
        // Arrange
        StaticMessageSource messages = new StaticMessageSource();
        messages.setUseCodeAsDefaultMessage(true);
        EnvoiLienReinitialisationAdaptateur envoi = new EnvoiLienReinitialisationAdaptateur(NON_CONFIGURE, messages,
                ProprietesConnexionLocale.avecAdresse("https://vinafood.example"), Runnable::run);

        // Act
        List<ILoggingEvent> lignes = capturer(envoi);

        // Assert
        assertThat(lignes).singleElement().satisfies(ligne -> assertThat(ligne.getFormattedMessage())
                .contains("CANAL_NON_CONFIGURE").doesNotContain("j@exemple.qc.ca", "c".repeat(43)));
    }

    private static List<ILoggingEvent> capturer(EnvoiLienReinitialisationAdaptateur envoi) {
        try (JournalCapture capture = JournalCapture.de(EnvoiLienReinitialisationAdaptateur.class)) {
            envoi.envoyer(new CourrielCompte("j@exemple.qc.ca"), new CodeOrganisation("camp-nord"), new JetonReinitialisation("c".repeat(43)),
                    Duration.ofMinutes(15));
            return capture.lignes();
        }
    }
}
