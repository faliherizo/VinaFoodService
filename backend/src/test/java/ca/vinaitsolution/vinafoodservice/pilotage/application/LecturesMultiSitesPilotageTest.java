package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur.ParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ReferencesDetection;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lectures multi-sites du pilotage (VF-34b, ADR 0163) : les sites passent en texte aux ports publiés et leurs lignes reviennent par
 * site ; les références d'une détection ne sont lues qu'une fois par requête.
 */
class LecturesMultiSitesPilotageTest {

    private final UUID camp = UUID.randomUUID();
    private final UUID cafeteria = UUID.randomUUID();

    @Test
    void doitPasserLesSitesEnTexteAuxPortsPublies() {
        // Act
        Set<String> textes = ParSiteMappeur.textes(Set.of(camp, cafeteria));

        // Assert
        assertThat(textes).containsExactlyInAnyOrder(camp.toString(), cafeteria.toString());
    }

    @Test
    void doitTraduireLesLignesPublieesDeChaqueSite() {
        // Arrange
        Map<String, List<Integer>> publiees = Map.of(camp.toString(), List.of(1, 2), cafeteria.toString(), List.of(3));

        // Act
        Map<UUID, List<String>> parSite = ParSiteMappeur.traduire(publiees, ligne -> "ligne " + ligne);

        // Assert
        assertThat(parSite).containsOnlyKeys(camp, cafeteria);
        assertThat(parSite.get(camp)).containsExactly("ligne 1", "ligne 2");
        assertThat(parSite.get(cafeteria)).containsExactly("ligne 3");
    }

    @Test
    void doitLireLesLibellesDUneDetectionUneSeuleFois() {
        // Arrange
        AtomicInteger lectures = new AtomicInteger();
        ReferencesDetection references = new ReferencesDetection(() -> {
            lectures.incrementAndGet();
            return Map.of(camp, "Dîner");
        });
        references.libelles();

        // Act
        Map<UUID, String> libelles = references.libelles();

        // Assert
        assertThat(libelles).containsEntry(camp, "Dîner");
        assertThat(lectures).hasValue(1);
    }

    @Test
    void doitNeRienLireTantQueLesLibellesNeSontPasDemandes() {
        // Arrange
        AtomicInteger lectures = new AtomicInteger();

        // Act
        new ReferencesDetection(() -> {
            lectures.incrementAndGet();
            return Map.of();
        });

        // Assert
        assertThat(lectures).hasValue(0);
    }
}
