package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat des traitements d'anomalies (écriture et lecture), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface TraitementsAnomaliesContrat {

    Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    TraitementsAnomaliesRepository ecriture();

    TraitementsAnomaliesLecture lecture();

    LocataireId locataire();

    LocataireId autreLocataire();

    @Test
    default void doitRendreLaDecisionDuDernierTraitementDeChaqueCle() {
        // Arrange
        UUID site = UUID.randomUUID();
        ecriture().ajouter(locataire(), traitement("A", site, EtatAnomalie.PRISE_EN_CHARGE, LE));
        ecriture().ajouter(locataire(), traitement("A", site, EtatAnomalie.JUSTIFIEE, LE.plusSeconds(60)));
        ecriture().ajouter(locataire(), traitement("B", site, EtatAnomalie.EXCLUE, LE));

        // Act
        Map<String, EtatAnomalie> etats = lecture().etats(locataire(), Set.of("A", "B", "C"));

        // Assert
        assertThat(etats).containsExactlyInAnyOrderEntriesOf(Map.of("A", EtatAnomalie.JUSTIFIEE, "B", EtatAnomalie.EXCLUE));
    }

    @Test
    default void doitIsolerLesTenants() {
        // Arrange
        ecriture().ajouter(autreLocataire(), traitement("A", UUID.randomUUID(), EtatAnomalie.PRISE_EN_CHARGE, LE));

        // Act
        Map<String, EtatAnomalie> etats = lecture().etats(locataire(), Set.of("A"));

        // Assert
        assertThat(etats).isEmpty();
    }

    @Test
    default void doitNeRienLireSansCle() {
        // Act
        Map<String, EtatAnomalie> etats = lecture().etats(locataire(), Set.of());

        // Assert
        assertThat(etats).isEmpty();
    }

    @Test
    default void doitRefuserUneLectureTropVaste() {
        // Arrange
        Set<String> cles = IntStream.rangeClosed(0, TraitementsAnomaliesLecture.CLES_MAX).mapToObj(Integer::toString)
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> lecture().etats(locataire(), cles)).isInstanceOf(RuntimeException.class)
                .hasMessageContaining("au plus " + TraitementsAnomaliesLecture.CLES_MAX);
    }

    private static TraitementAnomalie traitement(String cle, UUID site, EtatAnomalie decision, Instant le) {
        return new TraitementAnomalie(UUID.randomUUID(), new TraitementAnomalie.Cible(cle, site), decision,
                decision.exigeMotif() ? Optional.of("Inventaire refait") : Optional.empty(), new Acteur("chef"), le);
    }
}
