package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PresencesConvivesPilotageVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link PresencesConvivesPilotage}, exécuté contre la doublure mémoire et contre PostgreSQL (LSP, VF-51) : le tenant
 * offre deux repas par jour ; un jour sans présence réelle compte l'effectif des contingents présents à chaque repas.
 */
public interface PresencesConvivesPilotageContrat {

    LocalDate PREMIER = LocalDate.of(2026, 11, 2);
    LocalDate TROISIEME = LocalDate.of(2026, 11, 4);

    PresencesConvivesPilotage presences();

    /** Un tenant qui offre deux repas chaque jour. */
    LocataireId tenant();

    void presenceReelle(LocataireId locataire, UUID site, LocalDate jour, int nombre);

    /** Contingent de cet effectif, présent sur le site sans interruption depuis la première arrivée. */
    void cedule(LocataireId locataire, UUID site, int effectif, LocalDate premiereArrivee);

    @Test
    default void doitCompterLesPresencesReellesEtPrevoirLesJoursSansSaisie() {
        // Arrange
        LocataireId locataire = tenant();
        UUID camp = UUID.randomUUID();
        UUID cafeteria = UUID.randomUUID();
        presenceReelle(locataire, camp, PREMIER, 40);
        presenceReelle(locataire, camp, PREMIER, 35);
        presenceReelle(locataire, camp, PREMIER.plusDays(1), 30);
        cedule(locataire, camp, 20, PREMIER.minusDays(10));
        presenceReelle(locataire, cafeteria, PREMIER, 12);

        // Act
        Map<UUID, PresencesConvivesPilotageVue> lues = presences().presences(locataire,
                new CriteresJoursSites(Set.of(camp, cafeteria, UUID.randomUUID()), PREMIER, TROISIEME));

        // Assert
        assertThat(lues).containsOnlyKeys(camp, cafeteria);
        assertThat(lues.get(camp)).isEqualTo(new PresencesConvivesPilotageVue(105, 40, 1));
        assertThat(lues.get(cafeteria)).isEqualTo(new PresencesConvivesPilotageVue(12, 0, 2));
    }

    @Test
    default void doitIgnorerUnAutreTenantUnSiteSansPresenceDansLaPeriodeEtNeRienLireSansSite() {
        // Arrange
        LocataireId locataire = tenant();
        UUID camp = UUID.randomUUID();
        UUID horsPeriode = UUID.randomUUID();
        presenceReelle(tenant(), camp, PREMIER, 40);
        presenceReelle(locataire, horsPeriode, PREMIER.minusDays(1), 40);
        cedule(locataire, horsPeriode, 10, TROISIEME.plusDays(1));

        // Act
        Map<UUID, PresencesConvivesPilotageVue> lues = presences().presences(locataire, new CriteresJoursSites(Set.of(camp, horsPeriode),
                PREMIER, TROISIEME));

        // Assert
        assertThat(lues).isEmpty();
        assertThat(presences().presences(locataire, new CriteresJoursSites(Set.of(), PREMIER, TROISIEME))).isEmpty();
    }
}
