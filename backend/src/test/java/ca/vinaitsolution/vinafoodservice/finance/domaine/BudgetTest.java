package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ApprobationBudgetParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionBudgetInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.AUTEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Budget versionné et approuvé, écriture du journal et seuils d'alerte (VF-22, EF-51, EF-52 ; ADR 0159, 0160). */
class BudgetTest {

    private final LocataireId locataire = FinanceFabrique.locataire();

    @Test
    void doitSaisirUnBudgetEnBrouillonSansRevisionApprouvee() {
        // Act
        Budget budget = BudgetsFabrique.brouillon(locataire, FinanceFabrique.site());

        // Assert
        assertThat(budget.etat()).isEqualTo(EtatBudget.BROUILLON);
        assertThat(budget.approuvee()).isEmpty();
        assertThat(budget.courante().numero()).isEqualTo(1);
        assertThat(budget.courante().montants().annuel()).isEqualByComparingTo("120000");
        assertThat(budget.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(budget.locataire()).isEqualTo(locataire);
        assertThat(budget.affectation().exercice()).isEqualTo(BudgetsFabrique.EXERCICE);
        assertThat(budget.id()).isNotNull();
    }

    @Test
    void doitApprouverLaRevisionCouranteParUneAutrePersonne() {
        // Arrange
        Budget budget = BudgetsFabrique.brouillon(locataire, FinanceFabrique.site());

        // Act
        budget.approuver(modification(0, APPROBATEUR));

        // Assert
        assertThat(budget.etat()).isEqualTo(EtatBudget.APPROUVE);
        assertThat(budget.approuvee()).hasValueSatisfying(revision -> {
            assertThat(revision.numero()).isEqualTo(1);
            assertThat(revision.approbation()).map(Acte::par).contains(APPROBATEUR);
        });
        assertThat(budget.revision().version().numero()).isEqualTo(1);
    }

    @Test
    void doitRefuserQueLAuteurApprouveSaRevision() {
        // Arrange
        Budget budget = BudgetsFabrique.brouillon(locataire, FinanceFabrique.site());

        // Act & Assert
        assertThatExceptionOfType(ApprobationBudgetParLAuteur.class).isThrownBy(() -> budget.approuver(modification(0, AUTEUR)));
    }

    @Test
    void doitRefuserDApprouverUneRevisionDejaApprouvee() {
        // Arrange
        Budget budget = BudgetsFabrique.approuve(locataire, FinanceFabrique.site());

        // Act & Assert
        assertThatExceptionOfType(TransitionBudgetInvalide.class).isThrownBy(() -> budget.approuver(modification(1, APPROBATEUR)));
    }

    @Test
    void doitRefuserUneApprobationSurUneVersionDepassee() {
        // Arrange
        Budget budget = BudgetsFabrique.approuve(locataire, FinanceFabrique.site());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> budget.approuver(modification(0, APPROBATEUR)));
    }

    @Test
    void doitGarderLaRevisionApprouveeQuandUneNouvelleRevisionEstSaisie() {
        // Arrange
        Budget budget = BudgetsFabrique.approuve(locataire, FinanceFabrique.site());

        // Act
        budget.reviser(BudgetsFabrique.mensuel("11000"), modification(1, AUTEUR));

        // Assert
        assertThat(budget.etat()).isEqualTo(EtatBudget.BROUILLON);
        assertThat(budget.courante().numero()).isEqualTo(2);
        assertThat(budget.courante().montants().annuel()).isEqualByComparingTo("132000");
        assertThat(budget.approuvee()).map(Budget.RevisionBudget::numero).contains(1);
        assertThat(budget.revisions()).hasSize(2);
        assertThat(budget.revision().version().numero()).isEqualTo(2);
    }

    @Test
    void doitRefuserUnBudgetSansRevision() {
        // Arrange
        Budget.Identite identite = new Budget.Identite(new BudgetId(UUID.randomUUID()), locataire);
        Budget.Affectation affectation = BudgetsFabrique.affectation(FinanceFabrique.site());
        Revision revision = Revision.initiale(AUTEUR, FinanceFabrique.LE);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Budget(identite, affectation, List.of(), revision));
    }

    @Test
    void doitRefuserUneRevisionNumeroteeAvantUn() {
        // Arrange
        Acte saisie = new Acte(AUTEUR, FinanceFabrique.LE);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Budget.RevisionBudget(0, BudgetsFabrique.mensuel("1"), saisie,
                Optional.empty()));
    }

    @Test
    void doitArrondirAuCentLeMontantDUneEcriture() {
        // Act
        Ecriture.Mouvement mouvement = new Ecriture.Mouvement(NatureEcriture.AJUSTEMENT, new BigDecimal("-12.005"), Devise.CAD);

        // Assert
        assertThat(mouvement.montant()).isEqualByComparingTo("-12.01");
    }

    @Test
    void doitRefuserUneEcritureDeMontantNul() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Ecriture.Mouvement(NatureEcriture.ENGAGEMENT, new BigDecimal("0.001"),
                Devise.CAD));
    }

    @Test
    void doitRefuserUnDeboursNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Ecriture.Mouvement(NatureEcriture.DEBOURS, new BigDecimal("-1"),
                Devise.CAD));
    }

    @Test
    void doitAccepterUnEngagementNegatifQuiLeveUnEngagementAnterieur() {
        // Act
        Ecriture.Mouvement mouvement = new Ecriture.Mouvement(NatureEcriture.ENGAGEMENT, new BigDecimal("-264"), Devise.CAD);

        // Assert
        assertThat(mouvement.montant()).isEqualByComparingTo("-264.00");
    }

    @Test
    void doitPartirDesSeuilsParDefautPuisLesRemplacerSurLaVersionLue() {
        // Arrange
        ParametresBudget parametres = ParametresBudget.parDefaut(locataire);
        SeuilsBudget nouveaux = new SeuilsBudget(new BigDecimal("3"), new BigDecimal("8"));

        // Act
        parametres.remplacer(nouveaux, modification(0, AUTEUR));

        // Assert
        assertThat(parametres.seuils()).isEqualTo(nouveaux);
        assertThat(parametres.revision().version().numero()).isEqualTo(1);
        assertThat(parametres.locataire()).isEqualTo(locataire);
    }

    @Test
    void doitInscrireUnDeboursPositifRattacheAUneSourceEtUnSite() {
        // Arrange
        SiteId site = FinanceFabrique.site();

        // Act
        Ecriture ecriture = BudgetsFabrique.ecriture(locataire, site, NatureEcriture.DEBOURS, "100");

        // Assert
        assertThat(ecriture.mouvement().montant()).isEqualByComparingTo("100.00");
        assertThat(ecriture.imputation().site()).isEqualTo(site);
        assertThat(ecriture.origine().source()).isEqualTo(SourceEcriture.COMMANDE);
        assertThat(ecriture.origine().rattachement()).isEqualTo(Ecriture.Rattachement.AUCUN);
        assertThat(ecriture.id()).isNotNull();
        assertThat(ecriture.locataire()).isEqualTo(locataire);
        assertThat(ecriture.inscrite()).isNotNull();
        assertThat(new CommandeId(ecriture.origine().fait()).valeur()).isEqualTo(ecriture.origine().fait());
    }
}
