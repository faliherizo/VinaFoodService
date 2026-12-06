package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.PasserelleComptableContrat;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurComptableFictifAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Stratégie de démonstration (VF-27) : aucun réseau ; un budget rattaché au centre de démonstration et un autre sans correspondance
 * (quarantaine), une facture sur une commande inconnue ; rien de neuf depuis un chargement réussi.
 */
class ConnecteurComptableFictifAdaptateurTest implements PasserelleComptableContrat {

    private final ConnecteurComptableFictifAdaptateur fictif = new ConnecteurComptableFictifAdaptateur(new HorlogeReglable(EchangesFabrique.LE));

    @Override
    public PasserelleComptable passerelle() {
        return fictif;
    }

    @Override
    public ConnecteurComptable connecteurComptable() {
        return ComptabiliteFabrique.connecteur(EchangesFabrique.locataire(), ConnecteurComptableFictifAdaptateur.CODE);
    }

    @Test
    void doitLireUnBudgetDeDemonstrationEtUnBudgetSansCorrespondance() {
        // Act
        List<BudgetExterneVue> budgets = fictif.budgets(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(budgets).extracting(BudgetExterneVue::reference, BudgetExterneVue::centreCouts, BudgetExterneVue::exercice)
                .containsExactly(tuple("BUD-DEMO-2026", "CC-DEMO-01", 2026),
                        tuple("BUD-DEMO-X2026", "CC-DEMO-99", 2026));
    }

    @Test
    void doitLireUneFactureDuFournisseurDeDemonstration() {
        // Act
        List<FactureExterneVue> factures = fictif.factures(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(factures).singleElement().satisfies(facture -> assertThat(List.of(facture.fournisseur(), facture.piece().commande()))
                .containsExactly("FRN-DEMO-01", "C-0000-0000"));
    }

    @Test
    void doitNeRienRendreDeNeufDepuisUnChargementReussi() {
        // Act
        List<List<?>> lus = List.of(fictif.budgets(connecteurComptable(), Optional.of(EchangesFabrique.LE)),
                fictif.factures(connecteurComptable(), Optional.of(EchangesFabrique.LE)),
                fictif.paiements(connecteurComptable(), Optional.empty()));

        // Assert
        assertThat(lus).containsOnly(List.of());
    }

    @Test
    void doitSePasserDAdresse() {
        // Act
        boolean exige = fictif.exigeAdresse();

        // Assert
        assertThat(exige).isFalse();
    }
}
