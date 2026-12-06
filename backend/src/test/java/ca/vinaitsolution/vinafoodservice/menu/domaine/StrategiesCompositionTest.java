package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCouvertureTypes;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueEquilibreCout;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueHarmonie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueNonRedondance;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRepetition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IntervalleMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.StatutRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Stratégies de composition, leur registre et le contrôle d'un cycle (VF-08, EF-20 à EF-22, ADR 0104 et 0119). */
class StrategiesCompositionTest {

    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final TypeRepasId souper = CompositionFabrique.typeRepas();
    private final FamilleId poulet = CompositionFabrique.famille();
    private final FamilleId feculent = CompositionFabrique.famille();
    private final RecetteId pouletRoti = CompositionFabrique.recette();
    private final RecetteId volAuVent = CompositionFabrique.recette();
    private final RecetteId puree = CompositionFabrique.recette();
    private final RegistreStrategies registre = new RegistreStrategies(List.of(new PolitiqueNonRedondance(), new PolitiqueHarmonie(),
            new PolitiqueEquilibreCout(), new PolitiqueRepetition(), new PolitiqueCouvertureTypes()));

    @Test
    void doitSignalerDeuxMetsDeLaMemeFamilleAuMemeRepas() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(pouletRoti, puree, volAuVent)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, deFamille(poulet), volAuVent, deFamille(poulet),
                puree, deFamille(feculent));

        // Act
        List<Violation> violations = new PolitiqueNonRedondance().evaluer(menus, mets, CompositionFabrique.familles(Set.of(poulet,
                feculent)));

        // Assert
        assertThat(violations).containsExactly(new Violation(new RepasDuCycle(1, diner), List.of(pouletRoti, volAuVent),
                List.of(new Facteur("famille", poulet.valeur().toString()))));
    }

    @Test
    void doitNeSignalerQueLesTypesDeRepasVises() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, souper), List.of(pouletRoti, volAuVent)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, deFamille(poulet), volAuVent, deFamille(poulet));
        ParametresRegle auDinerSeulement = new ParametresRegle(Set.of(poulet), List.of(), Optional.empty(), Set.of(diner), Set.of());

        // Act
        List<Violation> violations = new PolitiqueNonRedondance().evaluer(menus, mets, auDinerSeulement);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void doitSignalerUnAccordProscritEntreDeuxMets() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(2, diner), List.of(puree, pouletRoti, volAuVent)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, deFamille(poulet), puree, deFamille(feculent));

        // Act
        List<Violation> violations = new PolitiqueHarmonie().evaluer(menus, mets,
                CompositionFabrique.accords(List.of(new Accord(poulet, feculent))));

        // Assert
        assertThat(violations).containsExactly(new Violation(new RepasDuCycle(2, diner), List.of(puree, pouletRoti),
                List.of(new Facteur("famillePremiere", poulet.valeur().toString()),
                        new Facteur("familleSeconde", feculent.valeur().toString()))));
    }

    @Test
    void doitAccepterUnMetsQuiPorteSeulLesDeuxFamilles() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(2, diner), List.of(pouletRoti, volAuVent)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, CompositionFabrique.mets(Optional.empty(), Set.of(poulet,
                feculent)));

        // Act
        List<Violation> violations = new PolitiqueHarmonie().evaluer(menus, mets,
                CompositionFabrique.accords(List.of(new Accord(poulet, feculent))));

        // Assert
        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 0"})
    void doitSignalerUnRepasQuiOffreTropDeMetsPlusChers(int seuil, int attendues) {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(pouletRoti, volAuVent, puree)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, CompositionFabrique.metsDansIntervalle(IntervalleMets.PLUS_CHER),
                volAuVent, CompositionFabrique.metsDansIntervalle(IntervalleMets.PLUS_CHER));

        // Act
        List<Violation> violations = new PolitiqueEquilibreCout().evaluer(menus, mets, CompositionFabrique.seuil(Optional.of(seuil)));

        // Assert
        assertThat(violations).hasSize(attendues);
    }

    @Test
    void doitPublierLeSeuilLesPlusChersEtLesNonClasses() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(pouletRoti, volAuVent, puree)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, CompositionFabrique.metsDansIntervalle(IntervalleMets.PLUS_CHER),
                volAuVent, CompositionFabrique.metsDansIntervalle(IntervalleMets.PLUS_CHER));

        // Act
        List<Violation> violations = new PolitiqueEquilibreCout().evaluer(menus, mets, CompositionFabrique.seuil(Optional.empty()));

        // Assert
        assertThat(violations).containsExactly(new Violation(new RepasDuCycle(1, diner), List.of(pouletRoti, volAuVent),
                List.of(new Facteur("seuil", "1"), new Facteur("plusChers", "2"), new Facteur("nonClasses", "1"))));
    }

    @Test
    void doitSignalerUnMetsQuiRevientTropTotEnRecommencantLeCycle() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(14, Map.of(new RepasDuCycle(2, diner), List.of(pouletRoti),
                new RepasDuCycle(13, diner), List.of(pouletRoti), new RepasDuCycle(7, souper), List.of(puree)));

        // Act
        List<Violation> violations = new PolitiqueRepetition().evaluer(menus, Map.of(), CompositionFabrique.seuil(Optional.of(5)));

        // Assert
        assertThat(violations).containsExactly(new Violation(new RepasDuCycle(2, diner), List.of(pouletRoti),
                List.of(new Facteur("seuil", "5"), new Facteur("ecart", "3"), new Facteur("jourPrecedent", "13"))));
    }

    @Test
    void doitSignalerDeuxRepasDuMemeJour() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(4, diner), List.of(puree),
                new RepasDuCycle(4, souper), List.of(puree)));

        // Act
        List<Violation> violations = new PolitiqueRepetition().evaluer(menus, Map.of(), CompositionFabrique.seuil(Optional.empty()));

        // Assert
        assertThat(violations).extracting(violation -> violation.facteurs().get(1)).containsExactly(new Facteur("ecart", "0"));
    }

    @Test
    void doitAccepterUnMetsServiUneFoisParCycle() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(4, diner), List.of(puree)));

        // Act
        List<Violation> violations = new PolitiqueRepetition().evaluer(menus, Map.of(), CompositionFabrique.seuil(Optional.of(7)));

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void doitNommerLesTypesDePlatManquantsHorsJourneesDException() {
        // Arrange
        TypePlatId grillade = new TypePlatId(java.util.UUID.fromString("00000000-0000-0000-0000-00000000000a"));
        TypePlatId casserole = new TypePlatId(java.util.UUID.fromString("00000000-0000-0000-0000-00000000000b"));
        MenusCycle menus = new MenusCycle(new DureeCycle(3), Set.of(3), new java.util.TreeMap<>(Map.of(new RepasDuCycle(1, diner), List.of(pouletRoti),
                new RepasDuCycle(2, diner), List.of(pouletRoti, puree))));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, CompositionFabrique.mets(Optional.of(grillade), Set.of()),
                puree, CompositionFabrique.mets(Optional.of(casserole), Set.of()));

        // Act
        List<Violation> violations = new PolitiqueCouvertureTypes().evaluer(menus, mets,
                CompositionFabrique.couverture(Set.of(diner), Set.of(casserole, grillade)));

        // Assert
        assertThat(violations).containsExactly(new Violation(new RepasDuCycle(1, diner), List.of(pouletRoti),
                List.of(new Facteur("typePlatManquant", casserole.valeur().toString()))));
    }

    @Test
    void doitPublierLesParametresEtLesBornesDeChaqueStrategie() {
        // Act
        List<PolitiqueComposition> strategies = registre.strategies();

        // Assert
        assertThat(strategies).extracting(PolitiqueComposition::code).containsExactly(new CodeStrategie("couverture-types"),
                new CodeStrategie("equilibre-cout"), new CodeStrategie("harmonie"), new CodeStrategie("non-redondance"),
                new CodeStrategie("repetition"));
        assertThat(strategies).extracting(PolitiqueComposition::bornesSeuil).containsExactly(Optional.empty(),
                Optional.of(new BornesSeuil(1, 8)), Optional.empty(), Optional.empty(), Optional.of(new BornesSeuil(1, 120)));
        assertThat(strategies).extracting(PolitiqueComposition::exigeCouts).containsExactly(false, true, false, false, false);
        assertThat(strategies.get(2).parametresAdmis()).containsExactlyInAnyOrder(Parametre.ACCORDS, Parametre.TYPES_REPAS);
    }

    @Test
    void doitRefuserUneStrategieDeclareeDeuxFois() {
        // Arrange
        List<PolitiqueComposition> enDouble = List.of(new PolitiqueHarmonie(), new PolitiqueHarmonie());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RegistreStrategies(enDouble));
    }

    @Test
    void doitNeRienTrouverPourUnCodeInconnu() {
        // Act
        Optional<PolitiqueComposition> strategie = registre.strategie(new CodeStrategie("inconnue"));

        // Assert
        assertThat(strategie).isEmpty();
    }

    @Test
    void doitExigerLesParametresDeLaStrategie() {
        // Arrange
        PolitiqueComposition couverture = new PolitiqueCouvertureTypes();

        // Act
        List<ErreurChamp> erreurs = registre.erreurs(couverture, CompositionFabrique.seuil(Optional.empty()));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("parametres.typesRepas", "menu.regle.parametre-requis"),
                new ErreurChamp("parametres.typesPlat", "menu.regle.parametre-requis"));
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "1, 0", "120, 0", "121, 1"})
    void doitBornerLeSeuilDeLaStrategie(int seuil, int attendues) {
        // Arrange
        PolitiqueComposition repetition = new PolitiqueRepetition();

        // Act
        List<ErreurChamp> erreurs = registre.erreurs(repetition, CompositionFabrique.seuil(Optional.of(seuil)));

        // Assert
        assertThat(erreurs).hasSize(attendues).allMatch(erreur -> erreur.equals(new ErreurChamp("parametres.seuil",
                "menu.regle.seuil-invalide")));
    }

    @Test
    void doitIgnorerUnSeuilPourUneStrategieSansBornes() {
        // Arrange
        PolitiqueComposition harmonie = new PolitiqueHarmonie();
        ParametresRegle parametres = new ParametresRegle(Set.of(), List.of(new Accord(poulet, feculent)), Optional.of(900), Set.of(),
                Set.of());

        // Act
        List<ErreurChamp> erreurs = registre.erreurs(harmonie, parametres);

        // Assert
        assertThat(erreurs).isEmpty();
    }

    @Test
    void doitPublierLesMetsNonClassesDeLaRegleMemeSansViolation() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(puree, pouletRoti, volAuVent)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, CompositionFabrique.metsDansIntervalle(IntervalleMets.PLUS_CHER));
        List<RecetteId> nonClasses = Stream.of(puree, volAuVent).sorted(Comparator.comparing(RecetteId::valeur))
                .toList();

        // Act
        List<Facteur> facteurs = new PolitiqueEquilibreCout().facteurs(menus, mets, CompositionFabrique.seuil(Optional.empty()));

        // Assert
        assertThat(facteurs).containsExactly(new Facteur("nonClasses", "2"),
                new Facteur("metsNonClasse", nonClasses.get(0).valeur().toString()),
                new Facteur("metsNonClasse", nonClasses.get(1).valeur().toString()));
    }

    @Test
    void doitNePublierAucunFacteurDeRegleQuandTousLesMetsSontClasses() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(pouletRoti)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, CompositionFabrique.metsDansIntervalle(IntervalleMets.PLUS_CHER));

        // Act
        List<Facteur> facteurs = new PolitiqueEquilibreCout().facteurs(menus, mets, CompositionFabrique.seuil(Optional.empty()));

        // Assert
        assertThat(facteurs).isEmpty();
    }

    @Test
    void doitPorterLesFacteursDeLaRegleAuResultatEtNeRienPublierPourUneAutreStrategie() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(puree)));
        RegleAppliquee equilibre = CompositionFabrique.regle("equilibre-cout", CompositionFabrique.seuil(Optional.empty()),
                Severite.AVERTISSEMENT);
        RegleAppliquee repetition = CompositionFabrique.regle("repetition", CompositionFabrique.seuil(Optional.of(2)),
                Severite.AVERTISSEMENT);

        // Act
        RapportControle rapport = new ControleCycle(registre).controler(List.of(equilibre, repetition), menus, Map.of());

        // Assert
        assertThat(rapport.resultats()).extracting(ResultatRegle::facteurs)
                .containsExactly(List.of(new Facteur("nonClasses", "1"), new Facteur("metsNonClasse", puree.valeur().toString())),
                        List.of());
    }

    @Test
    void doitControlerLesReglesBloquantesDAbordEtSignalerUneStrategieRetiree() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(pouletRoti, volAuVent)));
        Map<RecetteId, CaracteristiquesMets> mets = Map.of(pouletRoti, deFamille(poulet), volAuVent, deFamille(poulet));
        RegleAppliquee avertissement = CompositionFabrique.regle("non-redondance", CompositionFabrique.familles(Set.of(poulet)),
                Severite.AVERTISSEMENT);
        RegleAppliquee bloquante = CompositionFabrique.regle("repetition", CompositionFabrique.seuil(Optional.of(2)),
                Severite.BLOQUANTE);
        RegleAppliquee retiree = CompositionFabrique.regle("strategie-retiree", CompositionFabrique.seuil(Optional.empty()),
                Severite.BLOQUANTE);

        // Act
        RapportControle rapport = new ControleCycle(registre).controler(List.of(avertissement, retiree, bloquante), menus, mets);

        // Assert
        assertThat(rapport.resultats()).extracting(ResultatRegle::regle).containsExactly(bloquante, retiree, avertissement);
        assertThat(rapport.resultats()).extracting(ResultatRegle::statut)
                .containsExactly(StatutRegle.CONFORME, StatutRegle.STRATEGIE_INDISPONIBLE, StatutRegle.NON_CONFORME);
        assertThat(rapport.estBloquant()).isTrue();
    }

    @Test
    void doitOrdonnerDeuxReglesDeMemeStrategieParIdentifiant() {
        // Arrange
        RegleAppliquee premiere = CompositionFabrique.regle("harmonie", CompositionFabrique.accords(List.of()), Severite.BLOQUANTE);
        RegleAppliquee seconde = CompositionFabrique.regle("harmonie", CompositionFabrique.accords(List.of()), Severite.BLOQUANTE);
        List<RegleAppliquee> attendu = premiere.id().valeur().compareTo(seconde.id().valeur()) < 0 ? List.of(premiere, seconde)
                : List.of(seconde, premiere);

        // Act
        RapportControle rapport = new ControleCycle(registre).controler(List.of(seconde, premiere),
                CompositionFabrique.menus(7, Map.of()), Map.of());

        // Assert
        assertThat(rapport.resultats()).extracting(ResultatRegle::regle).containsExactlyElementsOf(attendu);
    }

    @ParameterizedTest
    @CsvSource({"equilibre-cout, true", "harmonie, false", "strategie-retiree, false"})
    void doitNeChiffrerQueSiUneRegleLitLeCout(String strategie, boolean exige) {
        // Arrange
        List<RegleAppliquee> regles = List.of(CompositionFabrique.regle(strategie, CompositionFabrique.seuil(Optional.of(1)),
                Severite.AVERTISSEMENT));

        // Act
        boolean exigeCouts = new ControleCycle(registre).exigeCouts(regles);

        // Assert
        assertThat(exigeCouts).isEqualTo(exige);
    }

    private static CaracteristiquesMets deFamille(FamilleId famille) {
        return CompositionFabrique.mets(Optional.empty(), Set.of(famille));
    }
}
