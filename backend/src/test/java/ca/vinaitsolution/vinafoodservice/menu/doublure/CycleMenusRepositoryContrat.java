package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port d'écriture des cycles, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface CycleMenusRepositoryContrat {

    CycleMenusRepository cycles();

    @Test
    default void doitRelireUnCycleDansSonTenant() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 14, "2026-11-02");
        cycles().ajouter(cycle);

        // Act
        Optional<CycleMenus> relu = cycles().charger(cycle.locataire(), cycle.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(cycle);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 14, "2026-11-02");
        cycles().ajouter(cycle);

        // Act
        Optional<CycleMenus> relu = cycles().charger(new LocataireId(UUID.randomUUID()), cycle.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitEnregistrerLesJourneesDExceptionPrevues() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 14, "2026-11-02");
        cycles().ajouter(cycle);
        JourneeThematiqueId pates = MenuFabrique.journee();
        JourneeThematiqueId pizza = MenuFabrique.journee();
        cycle.prevoirException(5, pates);
        cycle.prevoirException(12, pizza);
        cycles().mettreAJour(cycle);

        // Act
        Optional<CycleMenus> relu = cycles().charger(cycle.locataire(), cycle.id());

        // Assert
        assertThat(relu).get().extracting(CycleMenus::exceptions).isEqualTo(Map.of(5, pates, 12, pizza));
    }

    @Test
    default void doitEnregistrerLeRemplacementEtLeRetraitDUneJourneeDException() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 14, "2026-11-02");
        cycles().ajouter(cycle);
        cycle.prevoirException(5, MenuFabrique.journee());
        cycle.prevoirException(12, MenuFabrique.journee());
        cycles().mettreAJour(cycle);
        CycleMenus relu = cycles().charger(cycle.locataire(), cycle.id()).orElseThrow();
        JourneeThematiqueId bbq = MenuFabrique.journee();
        relu.prevoirException(5, bbq);
        relu.retirerException(12);
        cycles().mettreAJour(relu);

        // Act
        Optional<CycleMenus> apresRetrait = cycles().charger(cycle.locataire(), cycle.id());

        // Assert
        assertThat(apresRetrait).get().extracting(CycleMenus::exceptions).isEqualTo(Map.of(5, bbq));
    }
}
