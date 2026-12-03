package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de l'émetteur des sessions locales, exécuté contre la doublure et contre l'émetteur RS256 (LSP) : échéance au plus tôt de
 * l'inactivité et de la durée absolue comptée depuis l'authentification (plateforme : {@value #HEURES_MAXIMALES} h, resserrée par le
 * tenant) ; jeton propre à chaque génération.
 */
public interface EmetteurSessionLocaleContrat {

    Instant MAINTENANT = Instant.parse("2026-11-27T15:00:00Z");
    int HEURES_MAXIMALES = 8;
    LocataireId TENANT = new LocataireId(UUID.fromString("0f3c2b1a-0000-4000-8000-0000000002a1"));

    /** Émetteur réglé sur {@link #MAINTENANT} et une durée absolue de plateforme de {@value #HEURES_MAXIMALES} heures. */
    EmetteurSessionLocale emetteur();

    private static AuthentificationSession locale(int generation) {
        return new AuthentificationSession(MethodeAuthentification.LOCALE, generation, false);
    }

    private static PeriodeSession periode(Duration inactivite, Instant authentifieLe, Optional<DureeAbsolueSession> tenant) {
        return new PeriodeSession(inactivite, authentifieLe, tenant);
    }

    @Test
    default void doitExpirerAuBoutDeLaDureeDemandee() {
        // Act
        SessionLocaleVue session = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(1),
                periode(Duration.ofMinutes(30), MAINTENANT, Optional.empty()));

        // Assert
        assertThat(session.expireLe()).isEqualTo(MAINTENANT.plus(Duration.ofMinutes(30)));
        assertThat(session.jeton()).isNotBlank();
    }

    @Test
    default void doitBornerParLaDureeAbsolueDeLaPlateformeDepuisLAuthentification() {
        // Act
        SessionLocaleVue session = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(1),
                periode(Duration.ofMinutes(30), MAINTENANT.minus(Duration.ofHours(HEURES_MAXIMALES)).plus(Duration.ofMinutes(10)),
                        Optional.empty()));

        // Assert
        assertThat(session.expireLe()).isEqualTo(MAINTENANT.plus(Duration.ofMinutes(10)));
    }

    @Test
    default void doitBornerParLaDureeAbsolueDuTenantSiElleEstPlusStricte() {
        // Act
        SessionLocaleVue session = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(1),
                periode(Duration.ofMinutes(30), MAINTENANT.minus(Duration.ofMinutes(50)), Optional.of(new DureeAbsolueSession(60))));

        // Assert
        assertThat(session.expireLe()).isEqualTo(MAINTENANT.plus(Duration.ofMinutes(10)));
    }

    @Test
    default void doitEmettreUnJetonPropreAChaqueGeneration() {
        // Act
        SessionLocaleVue premiere = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(1),
                periode(Duration.ofMinutes(30), MAINTENANT, Optional.empty()));

        // Assert
        assertThat(emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(2),
                periode(Duration.ofMinutes(30), MAINTENANT, Optional.empty())).jeton())
                .isNotEqualTo(premiere.jeton());
    }
}
