package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Variante servie d'un gabarit au menu (VF-89, EF-02, ADR 0204) : valeurs, menus du cycle et composition d'un repas. */
class VariantesServiesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final RepasDuCycle repas = new RepasDuCycle(1, diner);
    private final RecetteId saute = CompositionFabrique.recette();
    private final RecetteId soupe = CompositionFabrique.recette();
    private final UUID lait = UUID.randomUUID();
    private final VarianteServie auLait = variante(1, lait);

    @Test
    void doitTrierLesChoixDUneVarianteEtDirePrevueUneVarianteSansChoix() {
        // Arrange
        UUID farine = UUID.randomUUID();

        // Act
        VarianteServie variante = new VarianteServie(new TreeMap<>(Map.of(3, farine, 1, lait)));

        // Assert
        assertThat(variante.choix().keySet()).containsExactly(1, 3);
        assertThat(variante.estPrevue()).isFalse();
        assertThat(VarianteServie.PREVUE.estPrevue()).isTrue();
    }

    @Test
    void doitRefuserUnRangNulOuInferieurAUn() {
        // Arrange
        SortedMap<Integer, UUID> rangZero = new TreeMap<>(Map.of(0, lait));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new VarianteServie(rangZero))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("variantes", VarianteServie.INVALIDE));
    }

    @Test
    void doitRefuserPlusDeChoixQueDIngredientsDUneVersion() {
        // Arrange
        SortedMap<Integer, UUID> trop = new TreeMap<>();
        IntStream.rangeClosed(1, VarianteServie.CHOIX_MAX + 1).forEach(rang -> trop.put(rang, lait));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new VarianteServie(trop))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("variantes", VarianteServie.INVALIDE));
    }

    @Test
    void doitRefuserUnRangAbsent() {
        // Arrange
        SortedMap<Integer, UUID> rangAbsent = new TreeMap<>(Comparator.nullsFirst(Comparator.<Integer>naturalOrder()));
        rangAbsent.put(null, lait);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new VarianteServie(rangAbsent))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("variantes", VarianteServie.INVALIDE));
    }

    @Test
    void doitRefuserUneDenreeAbsente() {
        // Arrange
        SortedMap<Integer, UUID> denreeAbsente = new TreeMap<>();
        denreeAbsente.put(1, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new VarianteServie(denreeAbsente))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("variantes", VarianteServie.INVALIDE));
    }

    @Test
    void doitRefuserPlusDeChoixQueDIngredientsDansUneVersion() {
        // Arrange
        SortedMap<Integer, UUID> choix = new TreeMap<>();
        IntStream.rangeClosed(1, VarianteServie.CHOIX_MAX + 1).forEach(rang -> choix.put(rang, UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new VarianteServie(choix));
    }

    @Test
    void doitIgnorerLesVariantesPrevuesEtServirTelQuePrevuUnMetsSansVariante() {
        // Act
        VariantesRepas variantes = new VariantesRepas(Map.of(saute, auLait, soupe, VarianteServie.PREVUE));

        // Assert
        assertThat(variantes.parMets()).containsOnlyKeys(saute);
        assertThat(variantes.de(soupe)).isEqualTo(VarianteServie.PREVUE);
        assertThat(variantes.de(saute)).isEqualTo(auLait);
        assertThat(variantes.estVide()).isFalse();
        assertThat(VariantesRepas.AUCUNE.estVide()).isTrue();
    }

    @Test
    void doitNeGarderQueLesVariantesDesMetsEncoreServis() {
        // Arrange
        VariantesRepas variantes = new VariantesRepas(Map.of(saute, auLait));

        // Act
        VariantesRepas gardees = variantes.restreintes(List.of(soupe));

        // Assert
        assertThat(gardees.estVide()).isTrue();
        assertThat(variantes.restreintes(List.of(saute, soupe))).isEqualTo(variantes);
    }

    @Test
    void doitServirUnMetsSelonSaCompositionPrevueSansVariante() {
        // Act
        MetsServi servi = MetsServi.prevu(saute);

        // Assert
        assertThat(servi.variante()).isEqualTo(VarianteServie.PREVUE);
        assertThatNullPointerException().isThrownBy(() -> new MetsServi(null, auLait));
        assertThatNullPointerException().isThrownBy(() -> new MetsServi(saute, null));
    }

    @Test
    void doitServirLesMetsDesMenusAvecLeurVarianteEtOublierCelleDUnRepasNonCompose() {
        // Arrange
        RepasDuCycle souper = new RepasDuCycle(2, diner);

        // Act
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(), new TreeMap<>(Map.of(repas, List.of(saute, soupe),
                new RepasDuCycle(3, diner), List.of(saute))), Map.of(repas, new VariantesRepas(Map.of(saute, auLait)),
                souper, new VariantesRepas(Map.of(saute, auLait))));

        // Assert
        assertThat(menus.servis(repas)).containsExactly(new MetsServi(saute, auLait), MetsServi.prevu(soupe));
        assertThat(menus.variantes(souper)).isEqualTo(VariantesRepas.AUCUNE);
        assertThat(menus.metsServis()).containsExactlyInAnyOrder(new MetsServi(saute, auLait), MetsServi.prevu(soupe),
                MetsServi.prevu(saute));
        assertThat(menus.variantes()).containsOnlyKeys(repas);
    }

    @Test
    void doitNeGarderQueLesVariantesDesMetsServisAuxMenus() {
        // Act
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(), new TreeMap<>(Map.of(repas, List.of(soupe))),
                Map.of(repas, new VariantesRepas(Map.of(saute, auLait))));

        // Assert
        assertThat(menus.variantes()).isEmpty();
        assertThat(menus.servis(new RepasDuCycle(5, diner))).isEmpty();
    }

    @Test
    void doitComposerUnRepasAvecUneVarianteEtLaTracer() {
        // Arrange
        CycleMenus cycle = brouillon();

        // Act
        ModificationMenu trace = cycle.composer(repas, new CycleMenus.Composition(new ChoixRepas(List.of(saute, soupe)),
                new VariantesRepas(Map.of(saute, auLait))), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.variantes(repas).de(saute)).isEqualTo(auLait);
        assertThat(cycle.menus().servis(repas)).containsExactly(new MetsServi(saute, auLait), MetsServi.prevu(soupe));
        assertThat(trace.changement()).isEqualTo(new ModificationMenu.Changement(List.of(), List.of(saute, soupe), VariantesRepas.AUCUNE,
                new VariantesRepas(Map.of(saute, auLait))));
    }

    @Test
    void doitTracerLeRetourALaCompositionPrevueMemeSiLesChoixNeChangentPas() {
        // Arrange
        CycleMenus cycle = brouillon();
        ChoixRepas choix = new ChoixRepas(List.of(saute));
        cycle.composer(repas, new CycleMenus.Composition(choix, new VariantesRepas(Map.of(saute, auLait))), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act
        ModificationMenu trace = cycle.composer(repas, new CycleMenus.Composition(choix, VariantesRepas.AUCUNE), Optional.empty(),
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.variantes(repas)).isEqualTo(VariantesRepas.AUCUNE);
        assertThat(trace.changement().variantesAvant()).isEqualTo(new VariantesRepas(Map.of(saute, auLait)));
        assertThat(cycle.modifications()).hasSize(2);
    }

    @Test
    void doitGarderLaVarianteDUnMetsResteQuandSeulsLesChoixSontRemplaces() {
        // Arrange
        CycleMenus cycle = brouillon();
        cycle.composer(repas, new CycleMenus.Composition(new ChoixRepas(List.of(saute, soupe)), new VariantesRepas(Map.of(saute, auLait))),
                Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act
        cycle.composer(repas, new ChoixRepas(List.of(soupe, saute)), Optional.empty(), CompositionFabrique.modification(1,
                CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.variantes(repas).de(saute)).isEqualTo(auLait);
    }

    @Test
    void doitNePorterAucuneVarianteSurUnRepasComposeParSesSeulsChoix() {
        // Arrange
        CycleMenus cycle = brouillon();

        // Act
        cycle.composer(new RepasDuCycle(2, diner), new ChoixRepas(List.of(saute)), Optional.empty(), CompositionFabrique.modification(0,
                CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.variantes(new RepasDuCycle(2, diner))).isEqualTo(VariantesRepas.AUCUNE);
    }

    @Test
    void doitOublierLaVarianteDUnMetsRetireOuDUnRepasEfface() {
        // Arrange
        CycleMenus cycle = brouillon();
        cycle.composer(repas, new CycleMenus.Composition(new ChoixRepas(List.of(saute, soupe)), new VariantesRepas(Map.of(saute, auLait))),
                Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act
        cycle.composer(repas, new ChoixRepas(List.of(soupe)), Optional.empty(), CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.variantes(repas)).isEqualTo(VariantesRepas.AUCUNE);
    }

    @Test
    void doitRefuserUneVarianteDUnMetsAbsentDesChoix() {
        // Arrange
        CycleMenus cycle = brouillon();
        CycleMenus.Composition composition = new CycleMenus.Composition(new ChoixRepas(List.of(soupe)),
                new VariantesRepas(Map.of(saute, auLait)));

        // Act
        Throwable refus = catchThrowable(() -> cycle.composer(repas, composition, Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF)));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class).extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("variantes", CycleMenus.VARIANTE_METS_ABSENT));
        assertThat(cycle.repas()).isEmpty();
    }

    @Test
    void doitRefuserPlusDeCinqCentsVariantesDistinctesDansLeCycle() {
        // Arrange
        CycleMenus cycle = brouillon();
        List<RepasDuCycle> repasDuCycle = IntStream.rangeClosed(1, 7).boxed().flatMap(jour -> IntStream.range(0, 72)
                .mapToObj(rang -> new RepasDuCycle(jour, CompositionFabrique.typeRepas()))).toList();
        IntStream.range(0, CycleMenus.METS_MAX).forEach(version -> cycle.composer(repasDuCycle.get(version),
                composition(saute, variante(1, UUID.randomUUID())), Optional.empty(),
                CompositionFabrique.modification(version, CompositionFabrique.CHEF)));
        CycleMenus.Composition derniere = composition(saute, variante(1, UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cycle.composer(repasDuCycle.get(CycleMenus.METS_MAX),
                        derniere, Optional.empty(), CompositionFabrique.modification(CycleMenus.METS_MAX, CompositionFabrique.CHEF)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("variantes", CycleMenus.VARIANTES_TROP_NOMBREUSES));
    }

    @Test
    void doitReconstituerLesSeulesVariantesDesMetsComposes() {
        // Act
        CycleMenus cycle = new CycleMenus(new CycleId(UUID.randomUUID()), locataire, MenuFabrique.planification(MenuFabrique.site(), 7,
                "2026-11-02"), new CycleMenus.Contenu(EtatCycle.BROUILLON, Map.of(), Map.of(repas, List.of(saute)),
                new CycleMenus.DetailsRepas(Map.of(repas, new VariantesRepas(Map.of(saute, auLait, soupe, auLait)), new RepasDuCycle(2, diner),
                        new VariantesRepas(Map.of(saute, auLait)))), CycleMenus.Suivi.INITIAL));

        // Assert
        assertThat(cycle.variantes(repas).parMets()).containsOnlyKeys(saute);
        assertThat(cycle.variantes(new RepasDuCycle(2, diner))).isEqualTo(VariantesRepas.AUCUNE);
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("incompletes")
    void doitRefuserUneCompositionIncomplete(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> incompletes() {
        return Stream.of(() -> new CycleMenus.Composition(null, VariantesRepas.AUCUNE),
                () -> new CycleMenus.Composition(new ChoixRepas(List.of()), null),
                () -> new ModificationMenu.Changement(List.of(), List.of(), null, VariantesRepas.AUCUNE),
                () -> new ModificationMenu.Changement(List.of(), List.of(), VariantesRepas.AUCUNE, null),
                () -> new VariantesRepas(null), () -> new VarianteServie(null));
    }

    private CycleMenus brouillon() {
        return MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");
    }

    private static CycleMenus.Composition composition(RecetteId mets, VarianteServie variante) {
        return new CycleMenus.Composition(new ChoixRepas(List.of(mets)), new VariantesRepas(Map.of(mets, variante)));
    }

    private static VarianteServie variante(int rang, UUID denree) {
        return new VarianteServie(new TreeMap<>(Map.of(rang, denree)));
    }
}
