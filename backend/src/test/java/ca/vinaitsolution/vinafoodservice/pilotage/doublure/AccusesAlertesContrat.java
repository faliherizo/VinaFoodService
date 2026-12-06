package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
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

/** Contrat des accusés d'alertes (écriture et lecture), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface AccusesAlertesContrat {

    Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    AccusesAlertesRepository ecriture();

    AccusesAlertesLecture lecture();

    /** Tenant de l'essai, inscrit s'il le faut. */
    LocataireId locataire();

    /** Un second tenant inscrit. */
    LocataireId autreLocataire();

    @Test
    default void doitRendreLEtatDuDernierAccuseDeChaqueCle() {
        // Arrange
        UUID site = UUID.randomUUID();
        ecriture().ajouter(locataire(), accuse("A", site, EtatAlerte.VUE, LE));
        ecriture().ajouter(locataire(), accuse("A", site, EtatAlerte.TRAITEE, LE.plusSeconds(60)));
        ecriture().ajouter(locataire(), accuse("B", site, EtatAlerte.VUE, LE));

        // Act
        Map<String, EtatAlerte> etats = lecture().etats(locataire(), Set.of("A", "B", "C"));

        // Assert
        assertThat(etats).containsExactlyInAnyOrderEntriesOf(Map.of("A", EtatAlerte.TRAITEE, "B", EtatAlerte.VUE));
    }

    @Test
    default void doitIsolerLesTenants() {
        // Arrange
        ecriture().ajouter(autreLocataire(), accuse("A", UUID.randomUUID(), EtatAlerte.VUE, LE));

        // Act
        Map<String, EtatAlerte> etats = lecture().etats(locataire(), Set.of("A"));

        // Assert
        assertThat(etats).isEmpty();
    }

    @Test
    default void doitNeRienLireSansCle() {
        // Act
        Map<String, EtatAlerte> etats = lecture().etats(locataire(), Set.of());

        // Assert
        assertThat(etats).isEmpty();
    }

    @Test
    default void doitRefuserUneLectureTropVaste() {
        // Arrange
        Set<String> cles = IntStream.rangeClosed(0, AccusesAlertesLecture.CLES_MAX).mapToObj(Integer::toString).collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> lecture().etats(locataire(), cles)).isInstanceOf(RuntimeException.class)
                .hasMessageContaining("au plus " + AccusesAlertesLecture.CLES_MAX);
    }

    private static AccuseAlerte accuse(String cle, UUID site, EtatAlerte etat, Instant le) {
        return new AccuseAlerte(UUID.randomUUID(), new AccuseAlerte.Cible(cle, site), etat,
                etat == EtatAlerte.TRAITEE ? Optional.of("Utilisé au dîner") : Optional.empty(), new Acteur("chef"), le);
    }
}
