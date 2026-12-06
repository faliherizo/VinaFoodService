package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueNonRedondance;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiquePopulariteMinimale;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopulariteRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Menus composés selon la popularité (VF-17, EF-24 ; ADR 0104, 0126) : la popularité prévue d'un mets, partagée entre les mets d'un
 * même type ; la stratégie {@code popularite-minimale}, ses violations expliquées et les repas non estimés ; le contrôle qui ne
 * consulte la prévision que si une règle la lit ; la prochaine date où un jour du cycle est servi.
 *
 * <p>Cycle de 7 jours : au dîner du jour 1, deux casseroles (sauté, poulet), un dessert (pouding) et du pain sans type, prévus à
 * 70 % pour les casseroles et 30 % pour le dessert ; au dîner du jour 2, le sauté et le pouding, non estimés ; au souper du jour 1,
 * le sauté et le pouding, prévus à 95 % et 5 %.
 */
class PopulariteCompositionTest {

    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final TypeRepasId souper = CompositionFabrique.typeRepas();
    private final TypePlatId casserole = CompositionFabrique.typePlat();
    private final TypePlatId dessert = CompositionFabrique.typePlat();
    private final RecetteId saute = CompositionFabrique.recette();
    private final RecetteId poulet = CompositionFabrique.recette();
    private final RecetteId pouding = CompositionFabrique.recette();
    private final RecetteId pain = CompositionFabrique.recette();
    private final Map<RecetteId, TypePlatId> types = Map.of(saute, casserole, poulet, casserole, pouding, dessert);
    private final RepasDuCycle dinerUn = new RepasDuCycle(1, diner);
    private final RepasDuCycle dinerDeux = new RepasDuCycle(2, diner);
    private final RepasDuCycle souperUn = new RepasDuCycle(1, souper);
    private final MenusCycle menus = CompositionFabrique.menus(7, Map.of(dinerUn, List.of(saute, poulet, pouding, pain),
            dinerDeux, List.of(saute, pouding), souperUn, List.of(saute, pouding)));
    private final PopularitesCycle popularites = new PopularitesCycle(Map.of(
            dinerUn, PopulariteRepas.repartir(menus.choix(dinerUn), types, parts("70", "30"), 12),
            dinerDeux, PopulariteRepas.repartir(menus.choix(dinerDeux), types, Map.of(), 2),
            souperUn, PopulariteRepas.repartir(menus.choix(souperUn), types, parts("95", "5"), 8)));

    private Map<TypePlatId, BigDecimal> parts(String casseroles, String desserts) {
        return Map.of(casserole, new BigDecimal(casseroles), dessert, new BigDecimal(desserts));
    }

    private ParametresRegle seuil(int seuil, Set<TypeRepasId> repas) {
        return new ParametresRegle(Set.of(), List.of(), Optional.of(seuil), repas, Set.of());
    }

    @Test
    void doitPartagerLaPartDUnTypeEntreSesMetsDuRepas() {
        // Act
        PopulariteRepas popularite = popularites.de(dinerUn).orElseThrow();

        // Assert
        assertThat(popularite.estimee()).isTrue();
        assertThat(popularite.observations()).isEqualTo(12);
        assertThat(popularite.parMets()).containsOnlyKeys(saute, poulet, pouding);
        assertThat(popularite.de(saute)).hasValueSatisfying(part -> assertThat(part).isEqualByComparingTo("35.0"));
        assertThat(popularite.de(pain)).isEmpty();
    }

    @Test
    void doitNeDonnerAucunePopulariteAuxMetsDUnRepasNonEstime() {
        // Act
        PopulariteRepas popularite = popularites.de(dinerDeux).orElseThrow();

        // Assert
        assertThat(popularite.estimee()).isFalse();
        assertThat(popularite.parMets()).isEmpty();
        assertThat(PopularitesCycle.AUCUNE.de(dinerUn)).isEmpty();
    }

    @Test
    void doitSignalerChaqueMetsSousLeSeuilEnExpliquantSaPopularite() {
        // Arrange
        ParametresRegle parametres = seuil(10, Set.of(diner, souper));

        // Act
        List<Violation> violations = new PolitiquePopulariteMinimale().evaluer(menus, Map.of(), parametres, popularites);

        // Assert
        assertThat(violations).singleElement().satisfies(violation -> {
            assertThat(violation.repas()).isEqualTo(souperUn);
            assertThat(violation.mets()).containsExactly(pouding);
            assertThat(violation.facteurs()).containsExactly(new Facteur("seuil", "10"), new Facteur("popularitePrevue", "5.0"),
                    new Facteur("observations", "8"));
        });
    }

    @Test
    void doitSignalerTousLesMetsDesRepasVisesSousUnSeuilEleve() {
        // Arrange
        ParametresRegle parametres = seuil(40, Set.of(diner));

        // Act
        List<Violation> violations = new PolitiquePopulariteMinimale().evaluer(menus, Map.of(), parametres, popularites);

        // Assert
        assertThat(violations).extracting(Violation::repas, violation -> violation.mets().getFirst())
                .containsExactly(tuple(dinerUn, saute), tuple(dinerUn, poulet), tuple(dinerUn, pouding));
    }

    @Test
    void doitPublierLeNombreDeRepasVisesNonEstimes() {
        // Arrange
        PolitiquePopulariteMinimale politique = new PolitiquePopulariteMinimale();

        // Act
        List<Facteur> facteurs = politique.facteurs(menus, Map.of(), seuil(10, Set.of(diner, souper)), popularites);

        // Assert
        assertThat(facteurs).containsExactly(new Facteur("repasNonEstimes", "1"));
        assertThat(politique.facteurs(menus, Map.of(), seuil(10, Set.of(souper)), popularites)).isEmpty();
    }

    @Test
    void doitNeRienJugerSansPopulariteLue() {
        // Act
        List<Violation> violations = new PolitiquePopulariteMinimale().evaluer(menus, Map.of(), seuil(50, Set.of(diner)));

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void doitDeclarerSesParametresEtSesBornes() {
        // Arrange
        PolitiquePopulariteMinimale politique = new PolitiquePopulariteMinimale();

        // Act
        Optional<BornesSeuil> bornes = politique.bornesSeuil();

        // Assert
        assertThat(bornes).contains(new BornesSeuil(1, 50));
        assertThat(politique.code()).isEqualTo(PolitiquePopulariteMinimale.CODE);
        assertThat(politique.parametresExiges()).containsExactly(Parametre.SEUIL);
        assertThat(politique.exigePopularites()).isTrue();
        assertThat(new PolitiqueNonRedondance().exigePopularites()).isFalse();
    }

    @Test
    void doitControlerLeCycleAvecLaPopulariteSeulementQuandElleEstConnue() {
        // Arrange
        ControleCycle controle = new ControleCycle(new RegistreStrategies(List.of(new PolitiqueNonRedondance(),
                new PolitiquePopulariteMinimale())));
        List<RegleAppliquee> regles = List.of(CompositionFabrique.regle("popularite-minimale", seuil(10, Set.of(souper)),
                Severite.AVERTISSEMENT), CompositionFabrique.regle("non-redondance", CompositionFabrique.familles(Set.of(
                CompositionFabrique.famille())), Severite.AVERTISSEMENT));

        // Act
        RapportControle rapport = controle.controler(regles, menus, Map.of(), popularites);

        // Assert
        assertThat(rapport.resultats()).extracting(resultat -> resultat.violations().size()).containsExactlyInAnyOrder(1, 0);
        assertThat(controle.controler(regles, menus, Map.of()).resultats()).allMatch(ResultatRegle::estConforme);
        assertThat(controle.exigePopularites(regles)).isTrue();
        assertThat(controle.exigePopularites(regles.subList(1, 2))).isFalse();
    }

    @ParameterizedTest(name = "jour {0} à partir du {1} : {2}")
    @CsvSource({"3, 2026-11-01, 2026-11-04", "1, 2026-11-10, 2026-11-16", "2, 2026-11-10, 2026-11-10", "7, 2026-11-02, 2026-11-08"})
    void doitTrouverLaProchaineDateOuUnJourDuCycleEstServi(int jour, String aPartirDe, String attendue) {
        // Arrange
        DureeCycle duree = new DureeCycle(7);

        // Act
        LocalDate date = duree.prochaineDate(LocalDate.parse("2026-11-02"), jour, LocalDate.parse(aPartirDe));

        // Assert
        assertThat(date).isEqualTo(LocalDate.parse(attendue));
    }
}
