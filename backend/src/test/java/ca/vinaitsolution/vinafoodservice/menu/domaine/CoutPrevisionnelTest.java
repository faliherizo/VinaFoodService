package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.CalculCoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasAChiffrer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Coût prévisionnel par convive d'un cycle (VF-08, EF-11, ADR 0121) ; mets servis en variante (VF-89, ADR 0204). */
class CoutPrevisionnelTest {

    private final PolitiqueCoutConvivePartsEgales partsEgales = new PolitiqueCoutConvivePartsEgales();
    private final CalculCoutPrevisionnel calcul = new CalculCoutPrevisionnel(partsEgales);
    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final TypeRepasId souper = CompositionFabrique.typeRepas();
    private final RecetteId soupe = CompositionFabrique.recette();
    private final RecetteId poulet = CompositionFabrique.recette();
    private final RecetteId saumon = CompositionFabrique.recette();

    @Test
    void doitPartagerLeCoutDuRepasEnPartsEgales() {
        // Act
        CoutConvive cout = partsEgales.coutParConvive(repas(Optional.of(cout("3.00")), Optional.of(cout("4.50"))));

        // Assert
        assertThat(cout.montant()).isEqualTo(new MontantPrevu(new BigDecimal("3.75"), false));
        assertThat(cout.parts()).allSatisfy(part -> assertThat(part).isEqualByComparingTo("0.5"));
        assertThat(cout.ponderation()).isEqualTo(Ponderation.PARTS_EGALES);
    }

    @Test
    void doitRendreUnMinimumPartielSiUnChoixNAPasDeCout() {
        // Act
        CoutConvive cout = partsEgales.coutParConvive(repas(Optional.of(cout("3.00")), Optional.empty()));

        // Assert
        assertThat(cout.montant()).isEqualTo(new MontantPrevu(new BigDecimal("1.50"), true));
    }

    @Test
    void doitRendreUnMontantPartielSiUnCoutLEst() {
        // Act
        CoutConvive cout = partsEgales.coutParConvive(repas(Optional.of(new CoutMets(new BigDecimal("2.00"), true))));

        // Assert
        assertThat(cout.montant().estPartiel()).isTrue();
    }

    @Test
    void doitCompterZeroPourUnRepasSansChoix() {
        // Act
        CoutConvive cout = partsEgales.coutParConvive(new RepasAChiffrer(List.of(), Optional.empty()));

        // Assert
        assertThat(cout).isEqualTo(new CoutConvive(MontantPrevu.NUL, List.of(), Ponderation.PARTS_EGALES));
    }

    @Test
    void doitPublierLaRegleDuCoutParConviveQuiNeLitPasLaPopularite() {
        // Act
        String regle = calcul.regle();

        // Assert
        assertThat(regle).isEqualTo("parts-egales");
        assertThat(partsEgales.litPopularite()).isFalse();
    }

    @Test
    void doitSommerLesRepasParJourEtLesJoursDuCycle() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(soupe, poulet),
                new RepasDuCycle(1, souper), List.of(poulet), new RepasDuCycle(3, diner), List.of(saumon)));
        Map<MetsServi, CoutMets> couts = Map.of(MetsServi.prevu(soupe), cout("1.00"), MetsServi.prevu(poulet), cout("5.00"),
                MetsServi.prevu(saumon), new CoutMets(new BigDecimal("7.00"), true));

        // Act
        CoutPrevisionnel prevu = calcul.calculer(menus, CalculCoutPrevisionnel.Donnees.couts(couts));

        // Assert
        assertThat(prevu.jours()).containsExactly(Map.entry(1, new MontantPrevu(new BigDecimal("8.00"), false)),
                Map.entry(3, new MontantPrevu(new BigDecimal("7.00"), true)));
        assertThat(prevu.cycle()).isEqualTo(new MontantPrevu(new BigDecimal("15.00"), true));
        assertThat(prevu.metsIncomplets()).containsExactly(saumon);
        assertThat(prevu.repasDuJour(1)).containsExactlyInAnyOrder(new RepasDuCycle(1, diner), new RepasDuCycle(1, souper));
        assertThat(prevu.moyenneParJour(new DureeCycle(7)).arrondi()).isEqualByComparingTo("2.14");
        assertThat(prevu.repasPonderes(Ponderation.PARTS_EGALES)).isEqualTo(3);
        assertThat(prevu.repasPonderes(Ponderation.POPULARITE)).isZero();
    }

    @Test
    void doitNommerUnMetsSansCout() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(2, diner), List.of(soupe)));

        // Act
        CoutPrevisionnel prevu = calcul.calculer(menus, CalculCoutPrevisionnel.Donnees.couts(Map.of()));

        // Assert
        assertThat(prevu.metsIncomplets()).containsExactly(soupe);
        assertThat(prevu.cycle()).isEqualTo(new MontantPrevu(new BigDecimal("0"), true));
    }

    @Test
    void doitChiffrerLeMetsServiEnVarianteAuCoutDeSaVariante() {
        // Arrange
        VarianteServie lait = new VarianteServie(new TreeMap<>(Map.of(1, UUID.randomUUID())));
        RepasDuCycle repas = new RepasDuCycle(1, diner);
        MenusCycle menus = new MenusCycle(new DureeCycle(7), java.util.Set.of(), new TreeMap<>(Map.of(repas, List.of(poulet, soupe),
                new RepasDuCycle(2, diner), List.of(poulet))), Map.of(repas, new VariantesRepas(Map.of(poulet, lait))));
        Map<MetsServi, CoutMets> couts = Map.of(new MetsServi(poulet, lait), cout("2.00"), MetsServi.prevu(poulet), cout("6.00"),
                MetsServi.prevu(soupe), cout("1.00"));

        // Act
        CoutPrevisionnel prevu = calcul.calculer(menus, CalculCoutPrevisionnel.Donnees.couts(couts));

        // Assert
        assertThat(prevu.jours().get(1).arrondi()).isEqualByComparingTo("1.50");
        assertThat(prevu.jours().get(2).arrondi()).isEqualByComparingTo("6.00");
        assertThat(prevu.cycle().estPartiel()).isFalse();
        assertThat(prevu.metsIncomplets()).isEmpty();
    }

    @Test
    void doitNommerIncompletUnMetsDontLaVarianteNEstPasChiffree() {
        // Arrange
        VarianteServie lait = new VarianteServie(new TreeMap<>(Map.of(1, UUID.randomUUID())));
        RepasDuCycle repas = new RepasDuCycle(1, diner);
        MenusCycle menus = new MenusCycle(new DureeCycle(7), java.util.Set.of(), new TreeMap<>(Map.of(repas, List.of(poulet))),
                Map.of(repas, new VariantesRepas(Map.of(poulet, lait))));

        // Act
        CoutPrevisionnel prevu = calcul.calculer(menus, CalculCoutPrevisionnel.Donnees.couts(Map.of(MetsServi.prevu(poulet), cout("6.00"))));

        // Assert
        assertThat(prevu.metsIncomplets()).containsExactly(poulet);
        assertThat(prevu.cycle()).isEqualTo(new MontantPrevu(BigDecimal.ZERO, true));
    }

    @Test
    void doitTransmettreLesTypesEtLesPartsPrevuesALaPolitique() {
        // Arrange
        TypePlatId plat = new TypePlatId(UUID.randomUUID());
        RepasDuCycle repas = new RepasDuCycle(1, diner);
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(repas, List.of(poulet)));
        List<RepasAChiffrer> recus = new java.util.ArrayList<>();
        CalculCoutPrevisionnel espion = new CalculCoutPrevisionnel(new ca.vinaitsolution.vinafoodservice.menu.domaine.politique
                .PolitiqueCoutConvive() {
            @Override
            public String code() {
                return "espion";
            }

            @Override
            public boolean litPopularite() {
                return true;
            }

            @Override
            public CoutConvive coutParConvive(RepasAChiffrer aChiffrer) {
                recus.add(aChiffrer);
                return partsEgales.coutParConvive(aChiffrer);
            }
        });

        // Act
        espion.calculer(menus, new CalculCoutPrevisionnel.Donnees(Map.of(MetsServi.prevu(poulet), cout("4.00")), Map.of(poulet, plat),
                Map.of(repas, Map.of(plat, BigDecimal.ONE))));

        // Assert
        assertThat(recus).singleElement().satisfies(lu -> {
            assertThat(lu.choix()).containsExactly(new RepasAChiffrer.Choix(poulet, Optional.of(plat), Optional.of(cout("4.00"))));
            assertThat(lu.partsPrevues()).contains(Map.of(plat, BigDecimal.ONE));
        });
    }

    private RepasAChiffrer repas(Optional<CoutMets>... couts) {
        List<RecetteId> recettes = List.of(soupe, poulet, saumon);
        List<RepasAChiffrer.Choix> choix = new java.util.ArrayList<>();
        for (int rang = 0; rang < couts.length; rang++) {
            choix.add(new RepasAChiffrer.Choix(recettes.get(rang), Optional.empty(), couts[rang]));
        }
        return new RepasAChiffrer(choix, Optional.empty());
    }

    private static CoutMets cout(String montant) {
        return new CoutMets(new BigDecimal(montant), false);
    }
}
