package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.critere.CriteresCycles;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeExceptionVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port de lecture des cycles, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface CycleMenusLectureContrat {

    CycleMenusRepository cycles();

    CycleMenusLecture lecture();

    @Test
    default void doitLireLeDetailAvecSesJourneesDExceptionParJour() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 14, "2026-11-02");
        JourneeThematiqueId pates = MenuFabrique.journee();
        JourneeThematiqueId pizza = MenuFabrique.journee();
        cycle.prevoirException(12, pizza);
        cycle.prevoirException(5, pates);
        cycles().ajouter(cycle);

        // Act
        Optional<CycleDetailVue> lu = lecture().cycle(cycle.locataire(), cycle.id());

        // Assert
        assertThat(lu).get().extracting(CycleDetailVue::exceptions)
                .isEqualTo(List.of(new JourneeExceptionVue(5, pates.valeur()), new JourneeExceptionVue(12, pizza.valeur())));
    }

    @Test
    default void doitLireLesVariantesServiesDuDetail() {
        // Arrange
        CycleServi servi = cycleServantUneVariante();

        // Act
        Optional<CycleDetailVue> detail = lecture().cycle(servi.cycle().locataire(), servi.cycle().id());

        // Assert
        assertThat(detail).get().extracting(vue -> vue.repas().getFirst().variantes())
                .isEqualTo(Map.of(servi.saute().valeur(), Map.of(1, servi.lait())));
    }

    @Test
    default void doitLireLesVariantesServiesDesMenus() {
        // Arrange
        CycleServi servi = cycleServantUneVariante();

        // Act
        Optional<MenusDuCycleVue> menus = lecture().menus(servi.cycle().locataire(), servi.cycle().id());

        // Assert
        assertThat(menus).get().extracting(vue -> vue.menus().servis(servi.diner()))
                .isEqualTo(List.of(new MetsServi(servi.saute(), new VarianteServie(new TreeMap<>(Map.of(1, servi.lait()))))));
    }

    /** Cycle enregistré dont le dîner du jour 1 sert le sauté avec du lait au rang 1. */
    record CycleServi(CycleMenus cycle, RepasDuCycle diner, RecetteId saute, UUID lait) {
    }

    private CycleServi cycleServantUneVariante() {
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 7, "2026-11-02");
        cycles().ajouter(cycle);
        CycleMenus lu = cycles().charger(cycle.locataire(), cycle.id()).orElseThrow();
        RecetteId saute = CompositionFabrique.recette();
        UUID lait = UUID.randomUUID();
        RepasDuCycle diner = new RepasDuCycle(1, CompositionFabrique.typeRepas());
        lu.composer(diner, new CycleMenus.Composition(new ChoixRepas(List.of(saute)), new VariantesRepas(Map.of(saute,
                new VarianteServie(new TreeMap<>(Map.of(1, lait)))))), Optional.empty(), CompositionFabrique.modification(0,
                CompositionFabrique.CHEF));
        cycles().enregistrer(lu, VersionAgregat.INITIALE);
        return new CycleServi(cycle, diner, saute, lait);
    }

    @Test
    default void doitNeRienLireDepuisUnAutreTenant() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 14, "2026-11-02");
        cycles().ajouter(cycle);

        // Act
        Optional<CycleDetailVue> lu = lecture().cycle(new LocataireId(UUID.randomUUID()), cycle.id());

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitListerDuPlusRecentAuPlusAncienPremierJourParPage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleMenus automne = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 14, "2026-11-02");
        CycleMenus hiver = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 21, "2027-01-04");
        cycles().ajouter(automne);
        cycles().ajouter(hiver);
        cycles().ajouter(MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 7, "2027-02-01"));

        // Act
        Page<CycleVue> page = lecture().cycles(locataire, new CriteresCycles(Optional.empty()), new Pagination(1, 1));

        // Assert
        assertThat(List.of(page.elements().getFirst().id(), page.total())).containsExactly(hiver.id().valeur(), 2L);
    }

    @Test
    default void doitNeListerQueLesSitesRetenus() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId camp = MenuFabrique.site();
        cycles().ajouter(MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02"));
        cycles().ajouter(MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-09"));

        // Act
        Page<CycleVue> page = lecture().cycles(locataire, new CriteresCycles(Optional.of(Set.of(camp.valeur()))),
                new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(CycleVue::siteId).containsExactly(camp.valeur());
    }

    @Test
    default void doitNeRienListerPourUnEnsembleDeSitesVide() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        cycles().ajouter(MenuFabrique.brouillon(locataire, MenuFabrique.site(), 14, "2026-11-02"));

        // Act
        Page<CycleVue> page = lecture().cycles(locataire, new CriteresCycles(Optional.of(Set.of())), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isZero();
    }
}
