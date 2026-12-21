package ca.vinaitsolution.vinafoodservice.conventions;

import ca.vinaitsolution.vinafoodservice.bdd.socle.CouvertureExigences;
import ca.vinaitsolution.vinafoodservice.bdd.socle.CouvertureExigences.Dispense;
import ca.vinaitsolution.vinafoodservice.bdd.socle.CouvertureExigences.Scenario;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Porte des exigences (VF-62) : chaque exigence du client a un scénario BDD qui la nomme et l'exerce, ou une entrée justifiée dans
 * {@code src/bdd/resources/exigences/exigences.json}. Une exigence ajoutée sans preuve fait échouer la suite d'architecture.
 */
@Tag("architecture")
class CouvertureDesExigencesTest {

    private static final Path DEPOT = Path.of("..");
    private static final CouvertureExigences COUVERTURE = CouvertureExigences.lire(
            Path.of("src", "bdd", "resources", "exigences", "exigences.json"), Path.of("src", "bdd", "scenarios"));

    @Test
    void chaqueExigenceAUnScenarioOuUneEntreeJustifiee() {
        // Act
        List<String> sansPreuve = COUVERTURE.sansPreuve();

        // Assert
        assertThat(COUVERTURE.identifiants()).hasSize(99);
        assertThat(COUVERTURE.scenarios()).hasSizeGreaterThan(600);
        assertThat(sansPreuve).as("exigences sans scénario ni entrée dans exigences.json").isEmpty();
    }

    @Test
    void aucunTitreNeCiteUneExigenceQuiNExistePas() {
        // Act
        List<String> inconnues = COUVERTURE.inconnues();

        // Assert
        assertThat(inconnues).isEmpty();
    }

    @Test
    void chaqueEntreeDeLaListeDonneSonMotifEtUnePreuveQuiExiste() {
        // Act
        List<String> malJustifiees = COUVERTURE.dispensesMalJustifiees(DEPOT);

        // Assert
        assertThat(malJustifiees).as("motif trop court, ou preuve absente du dépôt").isEmpty();
    }

    @Test
    void laListeNeContreditPasLesScenarios() {
        // Act
        List<String> contredites = COUVERTURE.dispensesContredites();

        // Assert
        assertThat(contredites).as("entrée entière malgré un scénario, ou partielle sans scénario").isEmpty();
    }

    @Test
    void aucuneExigenceNEstNommeeParDesRefusSeulement() {
        // Act
        List<String> jamaisExercees = COUVERTURE.jamaisExercees();

        // Assert
        assertThat(jamaisExercees).as("exigences dont chaque scénario ne montre qu'un refus").isEmpty();
    }

    @Test
    void laPorteDetecteChaqueManquement() {
        // Arrange
        Scenario refus = new Scenario("essai.md", "EF-01 — Refusé", "Alors la réponse a le statut 403");
        Scenario fauteDeFrappe = new Scenario("essai.md", "EF-99 — Lu", "Alors la réponse a le statut 200");
        Dispense contredite = new Dispense("EF-01", false, "trop court", List.of("docs/absent.md"));

        // Act
        CouvertureExigences fautive = new CouvertureExigences(Set.of("EF-01", "EF-02"), List.of(contredite), List.of(refus, fauteDeFrappe));

        // Assert
        assertThat(fautive.sansPreuve()).containsExactly("EF-02");
        assertThat(fautive.inconnues()).containsExactly("EF-99");
        assertThat(fautive.dispensesContredites()).containsExactly("EF-01");
        assertThat(fautive.dispensesMalJustifiees(DEPOT)).containsExactly("EF-01");
        assertThat(fautive.jamaisExercees()).containsExactly("EF-01");
    }
}
