package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutBudget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.EXERCICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;

/** Consommation d'un budget, régularisation d'un achat et prévisionnel calculé (VF-22, EF-51 à EF-53 ; ADR 0104, 0160). */
class ServicesBudgetTest {

    private static final RepartitionBudget DIX_MILLE = BudgetsFabrique.mensuel("10000");
    private static final LocalDate FIN_JUIN = LocalDate.of(2026, 6, 30);

    private static ConsommationBudget.Mesure mesure(LocalDate aujourdhui) {
        return new ConsommationBudget.Mesure(EXERCICE, aujourdhui, SeuilsBudget.PAR_DEFAUT);
    }

    private static Cumuls realise(String realise, String engage) {
        return Cumuls.AUCUN.plus(NatureEcriture.COMPTE_A_PAYER, q(realise)).plus(NatureEcriture.ENGAGEMENT, q(engage));
    }

    @ParameterizedTest
    @CsvSource({"50000, -16.7, CONFORME", "63000, 5.0, AVERTISSEMENT", "66000, 10.0, CRITIQUE"})
    void doitMesurerLEcartDuRealiseAuBudgetDuJour(String montant, BigDecimal ecart, StatutBudget statut) {
        // Act
        ConsommationBudget.Consommation consommation = ConsommationBudget.site(Optional.of(DIX_MILLE), realise(montant, "1000"),
                mesure(FIN_JUIN));

        // Assert
        assertThat(consommation.budgetAnnuel()).isEqualByComparingTo("120000");
        assertThat(consommation.budgetAuJour()).isEqualByComparingTo("60000");
        assertThat(consommation.ecart()).contains(ecart);
        assertThat(consommation.statut()).isEqualTo(statut);
        assertThat(consommation.disponible()).isEqualByComparingTo(q("119000").subtract(q(montant)));
        assertThat(consommation.aUnBudget()).isTrue();
    }

    @Test
    void doitNePasMesurerDEcartAvantLExercice() {
        // Act
        ConsommationBudget.Consommation consommation = ConsommationBudget.site(Optional.of(DIX_MILLE), realise("10", "0"),
                mesure(LocalDate.of(2025, 12, 1)));

        // Assert
        assertThat(consommation.budgetAuJour()).isEqualByComparingTo("0");
        assertThat(consommation.ecart()).isEmpty();
        assertThat(consommation.statut()).isEqualTo(StatutBudget.CONFORME);
    }

    @Test
    void doitMesurerTouteLAnneeApresLExercice() {
        // Act
        ConsommationBudget.Consommation consommation = ConsommationBudget.site(Optional.of(DIX_MILLE), Cumuls.AUCUN,
                mesure(LocalDate.of(2027, 2, 1)));

        // Assert
        assertThat(consommation.budgetAuJour()).isEqualByComparingTo("120000");
        assertThat(consommation.ecart()).contains(q("-100.0"));
    }

    @Test
    void doitStatuerSansBudgetUnSiteSansRevisionApprouvee() {
        // Act
        ConsommationBudget.Consommation consommation = ConsommationBudget.site(Optional.empty(), realise("500", "0"), mesure(FIN_JUIN));

        // Assert
        assertThat(consommation.statut()).isEqualTo(StatutBudget.SANS_BUDGET);
        assertThat(consommation.budgetAnnuel()).isEqualByComparingTo("0");
        assertThat(consommation.ecart()).isEmpty();
        assertThat(consommation.disponible()).isEqualByComparingTo("-500");
        assertThat(consommation.aUnBudget()).isFalse();
    }

    @Test
    void doitSommerLesSitesDansLaConsommationDEnsemble() {
        // Arrange
        ConsommationBudget.Consommation avecBudget = ConsommationBudget.site(Optional.of(DIX_MILLE), realise("63000", "0"), mesure(FIN_JUIN));
        ConsommationBudget.Consommation sansBudget = ConsommationBudget.site(Optional.empty(), realise("3000", "200"), mesure(FIN_JUIN));

        // Act
        ConsommationBudget.Consommation ensemble = ConsommationBudget.ensemble(List.of(avecBudget, sansBudget), SeuilsBudget.PAR_DEFAUT);

        // Assert
        assertThat(ensemble.cumuls().realise()).isEqualByComparingTo("66000");
        assertThat(ensemble.cumuls().engage()).isEqualByComparingTo("200");
        assertThat(ensemble.ecart()).contains(q("10.0"));
        assertThat(ensemble.statut()).isEqualTo(StatutBudget.CRITIQUE);
    }

    @Test
    void doitStatuerSansBudgetUnEnsembleDontAucunSiteNAdeBudget() {
        // Act
        ConsommationBudget.Consommation ensemble = ConsommationBudget.ensemble(List.of(), SeuilsBudget.PAR_DEFAUT);

        // Assert
        assertThat(ensemble.statut()).isEqualTo(StatutBudget.SANS_BUDGET);
        assertThat(ensemble.cumuls()).isEqualTo(Cumuls.AUCUN);
    }

    @ParameterizedTest
    @CsvSource({"2025-06-01, 0.0", "2026-12-06, 93.2", "2027-03-01, 100.0"})
    void doitDonnerLaPartEcouleeDeLExercice(LocalDate aujourdhui, BigDecimal attendue) {
        // Act
        BigDecimal part = ConsommationBudget.partEcoulee(EXERCICE, aujourdhui);

        // Assert
        assertThat(part).isEqualTo(attendue);
    }

    @Test
    void doitEngagerLaValeurDUneCommandeEnvoyee() {
        // Arrange
        RegularisationAchat.FaitsAchat faits = new RegularisationAchat.FaitsAchat(q("264"), Optional.empty(), Optional.empty());

        // Act
        Map<NatureEcriture, BigDecimal> ecarts = RegularisationAchat.ecarts(faits, new RegularisationAchat.Inscrit(q("0"), q("0")));

        // Assert
        assertThat(ecarts).containsExactly(Map.entry(NatureEcriture.ENGAGEMENT, q("264.00")));
    }

    @Test
    void doitLeverLEngagementEtConstaterLeRecuALaReception() {
        // Arrange
        RegularisationAchat.FaitsAchat faits = new RegularisationAchat.FaitsAchat(q("264"), Optional.of(q("260.004")), Optional.empty());

        // Act
        Map<NatureEcriture, BigDecimal> ecarts = RegularisationAchat.ecarts(faits, new RegularisationAchat.Inscrit(q("264"), q("0")));

        // Assert
        assertThat(ecarts).containsExactly(Map.entry(NatureEcriture.ENGAGEMENT, q("-264.00")),
                Map.entry(NatureEcriture.COMPTE_A_PAYER, q("260.00")));
    }

    @Test
    void doitPorterLeCompteAPayerAuMontantFacture() {
        // Arrange
        RegularisationAchat.FaitsAchat faits = new RegularisationAchat.FaitsAchat(q("264"), Optional.of(q("264")), Optional.of(q("276")));

        // Act
        Map<NatureEcriture, BigDecimal> ecarts = RegularisationAchat.ecarts(faits, new RegularisationAchat.Inscrit(q("0"), q("264")));

        // Assert
        assertThat(ecarts).containsExactly(Map.entry(NatureEcriture.COMPTE_A_PAYER, q("12.00")));
    }

    @Test
    void doitLibererLEngagementDUneCommandeAnnulee() {
        // Arrange
        RegularisationAchat.FaitsAchat faits = new RegularisationAchat.FaitsAchat(q("264"), Optional.empty(), Optional.empty(), true);

        // Act
        Map<NatureEcriture, BigDecimal> ecarts = RegularisationAchat.ecarts(faits, new RegularisationAchat.Inscrit(q("264"), q("0")));

        // Assert
        assertThat(ecarts).containsExactly(Map.entry(NatureEcriture.ENGAGEMENT, q("-264.00")));
    }

    @Test
    void doitNeRienInscrireQuandLeJournalEstAJour() {
        // Arrange
        RegularisationAchat.FaitsAchat faits = new RegularisationAchat.FaitsAchat(q("264"), Optional.empty(), Optional.of(q("276")));

        // Act
        Map<NatureEcriture, BigDecimal> ecarts = RegularisationAchat.ecarts(faits, new RegularisationAchat.Inscrit(q("0"), q("276")));

        // Assert
        assertThat(ecarts).isEmpty();
    }

    @Test
    void doitCalculerLeCoutPrevuParTypeDePlatEtPublierSesFacteurs() {
        // Arrange
        LocalDate lundi = LocalDate.of(2026, 11, 30);
        UUID diner = UUID.randomUUID();
        UUID souper = UUID.randomUUID();
        UUID dejeuner = UUID.randomUUID();
        UUID plat = UUID.randomUUID();
        UUID poulet = UUID.randomUUID();
        UUID boeuf = UUID.randomUUID();
        UUID soupe = UUID.randomUUID();
        UUID inconnue = UUID.randomUUID();
        CalculPrevisionnel.Sources sources = new CalculPrevisionnel.Sources(
                List.of(new CalculPrevisionnel.RepasPrevu(lundi, diner, 10), new CalculPrevisionnel.RepasPrevu(lundi, souper, 5)),
                List.of(new CalculPrevisionnel.MenuServi(lundi, diner, List.of(poulet, boeuf, soupe, inconnue)),
                        new CalculPrevisionnel.MenuServi(lundi, dejeuner, List.of(soupe))),
                Map.of(poulet, new CalculPrevisionnel.CoutRecette(Optional.of(plat), q("2.00"), false),
                        boeuf, new CalculPrevisionnel.CoutRecette(Optional.of(plat), q("4.00"), true),
                        soupe, new CalculPrevisionnel.CoutRecette(Optional.empty(), q("1.50"), false)));

        // Act
        CalculPrevisionnel.Prevision prevision = CalculPrevisionnel.calculer(sources);

        // Assert
        assertThat(prevision.montant()).isEqualTo(q("45.00"));
        assertThat(prevision.facteurs()).isEqualTo(new CalculPrevisionnel.Facteurs(15, 1, 1, 1, 1));
    }
}
