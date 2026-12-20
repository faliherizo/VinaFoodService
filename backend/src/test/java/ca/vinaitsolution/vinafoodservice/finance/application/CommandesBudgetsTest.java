package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerAchatCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.InscrireEcrituresCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirPrevisionnelCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancBudgets;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Saisie d'un budget et d'un prévisionnel, inscription d'écritures et imputation d'un achat sur la doublure (VF-22 ; ADR 0159, 0160). */
class CommandesBudgetsTest {

    private final BancBudgets banc = new BancBudgets();

    private SaisirBudgetCommande budget(UUID site, Optional<UUID> prestataire) {
        return new SaisirBudgetCommande(banc.locataire, new SaisirBudgetCommande.Saisie(Optional.of(site), prestataire, Optional.of(2026),
                BudgetsFabrique.saisies("1000"), Optional.empty(), SaisirBudgetCommande.Periode.AFFECTATION), BudgetsFabrique.AUTEUR);
    }

    @Test
    void doitRefuserLeBudgetDUnSiteHorsDeLaPorteeDeSaisie() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID cafeteria = banc.sources.site("CAFE");
        banc.restreindre(PermissionBudget.SAISIR, camp);
        SaisirBudgetCommande commande = budget(cafeteria, Optional.of(UUID.randomUUID()));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitRefuserLeBudgetDUnSiteInconnu() {
        // Arrange
        SaisirBudgetCommande commande = budget(UUID.randomUUID(), Optional.of(UUID.randomUUID()));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitExigerLePrestataireQuiDessertLeSite() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID cafeteria = banc.sources.site("CAFE");
        UUID prestataire = UUID.randomUUID();
        banc.sources.affecter(cafeteria, prestataire, "Cuisine du lac");
        SaisirBudgetCommande commande = budget(camp, Optional.of(prestataire));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("prestataireId", SaisirBudgetGestionnaire.PRESTATAIRE_NON_AFFECTE)));
    }

    @Test
    void doitExigerUnPrestataire() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        banc.sources.affecter(camp, UUID.randomUUID(), "Cuisine du lac");
        SaisirBudgetCommande commande = budget(camp, Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("prestataireId", SaisirBudgetGestionnaire.PRESTATAIRE_NON_AFFECTE)));
    }

    @Test
    void doitRefuserLePrevisionnelDUnSiteHorsDeLaPorteeDuPrestataire() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID cafeteria = banc.sources.site("CAFE");
        banc.restreindre(PermissionBudget.PREVISIONNEL, camp);
        SaisirPrevisionnelCommande commande = new SaisirPrevisionnelCommande(banc.locataire, cafeteria, "2026-W49",
                Optional.of(BigDecimal.TEN), new Acteur("gerant"));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisirPrevisionnel().traiter(commande)).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitRefuserLePrevisionnelDUnSiteInconnu() {
        // Arrange
        SaisirPrevisionnelCommande commande = new SaisirPrevisionnelCommande(banc.locataire, UUID.randomUUID(), "2026-W49",
                Optional.of(BigDecimal.TEN), new Acteur("gerant"));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisirPrevisionnel().traiter(commande)).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitNInscrireAucuneEcritureDeMontantNul() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        InscrireEcrituresCommande commande = new InscrireEcrituresCommande(banc.locataire,
                new InscrireEcrituresCommande.Fait(SourceEcriture.TRANSFERT, UUID.randomUUID(), "T-2026-0001", LocalDate.of(2026, 11, 30), "CAD"),
                List.of(new InscrireEcrituresCommande.Ligne(camp, NatureEcriture.CHARGE_INTERNE, BigDecimal.ZERO)));

        // Act
        banc.inscrire().traiter(commande);

        // Assert
        assertThat(banc.registres.derniereEcriture(banc.locataire)).isEmpty();
    }

    @Test
    void doitDaterDuJourUnAchatRecuQueLaCommandeImputeSansPiece() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID commande = UUID.randomUUID();
        banc.sources.acheter(commande, new AchatFinanceVue("C-2026-0009", camp, new BigDecimal("264"),
                Optional.of(new AchatFinanceVue.ReceptionFinance(LocalDate.of(2026, 11, 20), new BigDecimal("260")))));

        // Act
        banc.imputerAchat().traiter(new ImputerAchatCommande(banc.locataire, commande,
                new ImputerAchatCommande.Fait(SourceEcriture.COMMANDE, commande, Optional.empty())));

        // Assert
        assertThat(banc.registres.derniereEcriture(banc.locataire)).contains(LocalDate.of(2026, 12, 1));
    }
}
