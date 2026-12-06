package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.CalculCoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Coût prévisionnel par convive d'un cycle (VF-08, EF-11, ADR 0121). */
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
        MontantPrevu montant = partsEgales.coutParConvive(List.of(Optional.of(cout("3.00")), Optional.of(cout("4.50"))));

        // Assert
        assertThat(montant).isEqualTo(new MontantPrevu(new BigDecimal("3.75"), false));
    }

    @Test
    void doitRendreUnMinimumPartielSiUnChoixNAPasDeCout() {
        // Act
        MontantPrevu montant = partsEgales.coutParConvive(List.of(Optional.of(cout("3.00")), Optional.empty()));

        // Assert
        assertThat(montant).isEqualTo(new MontantPrevu(new BigDecimal("1.50"), true));
    }

    @Test
    void doitRendreUnMontantPartielSiUnCoutLEst() {
        // Act
        MontantPrevu montant = partsEgales.coutParConvive(List.of(Optional.of(new CoutMets(new BigDecimal("2.00"), true))));

        // Assert
        assertThat(montant.estPartiel()).isTrue();
    }

    @Test
    void doitCompterZeroPourUnRepasSansChoix() {
        // Act
        MontantPrevu montant = partsEgales.coutParConvive(List.of());

        // Assert
        assertThat(montant).isEqualTo(MontantPrevu.NUL);
    }

    @Test
    void doitPublierLaRegleDuCoutParConvive() {
        // Act
        String regle = calcul.regle();

        // Assert
        assertThat(regle).isEqualTo("parts-egales");
    }

    @Test
    void doitSommerLesRepasParJourEtLesJoursDuCycle() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(soupe, poulet),
                new RepasDuCycle(1, souper), List.of(poulet), new RepasDuCycle(3, diner), List.of(saumon)));
        Map<RecetteId, CoutMets> couts = Map.of(soupe, cout("1.00"), poulet, cout("5.00"),
                saumon, new CoutMets(new BigDecimal("7.00"), true));

        // Act
        CoutPrevisionnel prevu = calcul.calculer(menus, couts);

        // Assert
        assertThat(prevu.jours()).containsExactly(Map.entry(1, new MontantPrevu(new BigDecimal("8.00"), false)),
                Map.entry(3, new MontantPrevu(new BigDecimal("7.00"), true)));
        assertThat(prevu.cycle()).isEqualTo(new MontantPrevu(new BigDecimal("15.00"), true));
        assertThat(prevu.metsIncomplets()).containsExactly(saumon);
        assertThat(prevu.repasDuJour(1)).containsExactlyInAnyOrder(new RepasDuCycle(1, diner), new RepasDuCycle(1, souper));
        assertThat(prevu.moyenneParJour(new DureeCycle(7)).arrondi()).isEqualByComparingTo("2.14");
    }

    @Test
    void doitNommerUnMetsSansCout() {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(2, diner), List.of(soupe)));

        // Act
        CoutPrevisionnel prevu = calcul.calculer(menus, Map.of());

        // Assert
        assertThat(prevu.metsIncomplets()).containsExactly(soupe);
        assertThat(prevu.cycle()).isEqualTo(new MontantPrevu(new BigDecimal("0"), true));
    }

    private static CoutMets cout(String montant) {
        return new CoutMets(new BigDecimal(montant), false);
    }
}
