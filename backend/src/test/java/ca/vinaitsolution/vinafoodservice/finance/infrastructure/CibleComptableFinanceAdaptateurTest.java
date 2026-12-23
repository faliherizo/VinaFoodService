package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterBudgetComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterFactureComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterPaiementComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReviserBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DeboursDepasseSolde;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FournisseurFactureDiscordant;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancBudgets;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsMemoire;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.integration.adaptateur.CibleComptableFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureImporteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementImporteVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Cible comptable de la finance (VF-27, I7, I8) sur les gestionnaires réels et leurs doublures : un budget reçu est saisi, révisé
 * s'il diffère, ignoré s'il est identique ; une facture reçue passe par la saisie de la finance, une seule fois par numéro, avec le
 * fournisseur de sa commande ; un paiement devient un débours unique, borné au solde de la facture.
 */
class CibleComptableFinanceAdaptateurTest {

    private static final UniteDeTravailFinance UNITE = Supplier::get;
    private static final GenerateurIdentifiant IDENTIFIANTS = UUID::randomUUID;

    private final BancBudgets budgets = new BancBudgets();
    private final BancControlePrix controle = new BancControlePrix();
    private final BudgetsMemoire journal = new BudgetsMemoire(controle.registres);
    private final ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
    private final CommandeFactureeVue commande = controle.sources.commande("C-2026-0004", destination, Optional.of(ControlePrixFabrique.JOUR),
            "3");
    private final UUID site = budgets.sources.site("CAMP");
    private final CibleComptableFinanceAdaptateur cible = new CibleComptableFinanceAdaptateur(new CibleComptableFinanceAdaptateur.Importations(
            new ImporterBudgetComptableGestionnaire(new ImporterBudgetComptableGestionnaire.Lectures(budgets.registres, budgets.registres,
                    budgets.sources), new ImporterBudgetComptableGestionnaire.Actions(budgets.saisir(), new ReviserBudgetGestionnaire(
                    new AccesBudgets(budgets.registres, budgets.portee()), budgets.horloge)), budgets.horloge),
            new ImporterFactureComptableGestionnaire(controle.saisir(), controle.sources, UNITE),
            new ImporterPaiementComptableGestionnaire(controle.registres, journal, new ImporterPaiementComptableGestionnaire.Services(
                    controle.horloge, IDENTIFIANTS, UNITE))), UNITE);

    private BudgetImporteVue budget(String mensuel) {
        return new BudgetImporteVue("BUD-1", site, 2026, Collections.nCopies(12, new BigDecimal(mensuel)), "CAD");
    }

    private FactureImporteeVue facture(UUID fournisseur, String numero) {
        return new FactureImporteeVue(fournisseur, new FactureImporteeVue.PieceFactureImportee(numero, ControlePrixFabrique.JOUR,
                "C-2026-0004", null), List.of(new FactureImporteeVue.ArticleFactureImporte(commande.articles().getFirst().denreeId(),
                new BigDecimal("3"), new BigDecimal("92"))));
    }

    private PaiementImporteVue paiement(UUID fait, String numero, String montant) {
        return new PaiementImporteVue(fait, "PAI-1", destination.fournisseur().valeur(), numero, ControlePrixFabrique.JOUR,
                new BigDecimal(montant));
    }

    private List<BudgetVue> budgetsDuSite() {
        return budgets.registres.budgets(budgets.locataire, CriteresBudgets.pourControleInterne(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty()), new Pagination(1, 20)).elements();
    }

    @Test
    void doitSaisirUnBudgetRecuPourLePrestataireDuSite() {
        // Arrange
        budgets.sources.affecter(site, UUID.randomUUID(), "Cuisine boréale");

        // Act
        boolean importe = cible.importerBudget(budgets.locataire, budget("2500"));

        // Assert
        assertThat(importe).isTrue();
        assertThat(budgetsDuSite()).singleElement().satisfies(vue -> assertThat(vue.revisions().courante()).isEqualTo(1));
    }

    @Test
    void doitIgnorerUnBudgetIdentiquePuisReviserUnBudgetModifie() {
        // Arrange
        budgets.sources.affecter(site, UUID.randomUUID(), "Cuisine boréale");
        cible.importerBudget(budgets.locataire, budget("2500"));
        boolean identique = cible.importerBudget(budgets.locataire, budget("2500.00"));

        // Act
        boolean revise = cible.importerBudget(budgets.locataire, budget("2600"));

        // Assert
        assertThat(List.of(identique, revise)).containsExactly(false, true);
        assertThat(budgetsDuSite()).singleElement().satisfies(vue -> assertThat(vue.revisions().courante()).isEqualTo(2));
    }

    @Test
    void doitRefuserUnBudgetDUnSiteSansPrestataire() {
        // Arrange
        BudgetImporteVue recu = budget("2500");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cible.importerBudget(budgets.locataire, recu));
    }

    @Test
    void doitSaisirUneFactureUneSeuleFoisParNumero() {
        // Arrange
        boolean premiere = cible.importerFacture(controle.locataire, facture(destination.fournisseur().valeur(), "F-2026-0001"));

        // Act
        boolean seconde = cible.importerFacture(controle.locataire, facture(destination.fournisseur().valeur(), "F-2026-0001"));

        // Assert
        assertThat(List.of(premiere, seconde)).containsExactly(true, false);
    }

    @Test
    void doitRefuserUneFactureDUnAutreFournisseurQueCeluiDeLaCommande() {
        // Arrange
        FactureImporteeVue recue = facture(UUID.randomUUID(), "F-2026-0002");

        // Act & Assert
        assertThatExceptionOfType(FournisseurFactureDiscordant.class).isThrownBy(() -> cible.importerFacture(controle.locataire, recue));
    }

    @Test
    void doitInscrireUnPaiementEnDeboursUneSeuleFois() {
        // Arrange
        cible.importerFacture(controle.locataire, facture(destination.fournisseur().valeur(), "F-2026-0003"));
        UUID fait = UUID.randomUUID();
        boolean premier = cible.importerPaiement(controle.locataire, paiement(fait, "F-2026-0003", "100"));

        // Act
        boolean rejoue = cible.importerPaiement(controle.locataire, paiement(fait, "F-2026-0003", "100"));

        // Assert
        assertThat(List.of(premier, rejoue)).containsExactly(true, false);
    }

    @Test
    void doitBornerUnPaiementAuSoldeDeLaFacture() {
        // Arrange
        cible.importerFacture(controle.locataire, facture(destination.fournisseur().valeur(), "F-2026-0004"));
        PaiementImporteVue excedent = paiement(UUID.randomUUID(), "F-2026-0004", "276.01");

        // Act & Assert
        assertThatExceptionOfType(DeboursDepasseSolde.class).isThrownBy(() -> cible.importerPaiement(controle.locataire, excedent));
    }

    @Test
    void doitRefuserUnPaiementDUneFactureInconnue() {
        // Arrange
        PaiementImporteVue paiement = new PaiementImporteVue(UUID.randomUUID(), "PAI-2", destination.fournisseur().valeur(), "F-INCONNUE",
                LocalDate.parse("2026-12-01"), BigDecimal.ONE);

        // Act & Assert
        assertThatExceptionOfType(FactureIntrouvable.class).isThrownBy(() -> cible.importerPaiement(controle.locataire, paiement));
    }
}
