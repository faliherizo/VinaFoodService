package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Contrat du port vers le système comptable (VF-27), exécuté contre la doublure de démonstration et contre l'adaptateur SAP BTP face
 * au serveur simulé (LSP) : un code de protocole, des budgets et factures référencés, des paiements lisibles, un accusé d'écriture et
 * un essai de connexion sans effet.
 */
public interface PasserelleComptableContrat {

    PasserelleComptable passerelle();

    /** Connecteur réglé pour cette stratégie, face à un système comptable joignable. */
    ConnecteurComptable connecteurComptable();

    static EcritureSortanteVue ecriture(String nature) {
        return new EcritureSortanteVue(nature, "ENGAGEMENT:3f1c2a5e-0000-4000-8000-000000000001", "C-2026-0042",
                new EcritureSortanteVue.ImputationSortante("CC100", "F100", LocalDate.parse("2026-12-01")),
                new EcritureSortanteVue.SommeSortante(new BigDecimal("1250.40"), "CAD"));
    }

    @Test
    default void doitPorterUnCodeDeProtocole() {
        // Act
        String code = passerelle().protocole().code();

        // Assert
        assertThat(code).isNotBlank();
    }

    @Test
    default void doitLireDesBudgetsReferences() {
        // Act
        List<BudgetExterneVue> budgets = passerelle().budgets(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(budgets).isNotEmpty().extracting(BudgetExterneVue::reference).doesNotContainNull();
    }

    @Test
    default void doitLireDesFacturesReferencees() {
        // Act
        List<FactureExterneVue> factures = passerelle().factures(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(factures).isNotEmpty().extracting(FactureExterneVue::reference).doesNotContainNull();
    }

    @Test
    default void doitLireLesPaiementsSansEchec() {
        // Act
        List<PaiementExterneVue> paiements = passerelle().paiements(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(paiements).allSatisfy(paiement -> assertThat(paiement.reference()).isNotBlank());
    }

    @Test
    default void doitFaireAccuserUneEcriture() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> passerelle().envoyer(connecteurComptable(), ecriture("ENGAGEMENT")));
    }

    @Test
    default void doitReussirUnEssaiDeConnexion() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> passerelle().tester(connecteurComptable()));
    }
}
