package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ConsulterConsommationRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancBudgets;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.EXERCICE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Prestataires successifs d'un site (VF-45 ; ADR 0173) : un budget par prestataire sur sa période, écritures attribuées par date. */
class PrestatairesSuccessifsTest {

    private static final LocalDate PREMIER_JUILLET = LocalDate.of(2026, 7, 1);

    private final BancBudgets banc = new BancBudgets();
    private final UUID relais = banc.sources.site("RELAIS");
    private final UUID sortant = UUID.randomUUID();
    private final UUID entrant = UUID.randomUUID();

    /** Le sortant dessert le relais jusqu'au 1er juillet exclu, l'entrant à partir du 1er juillet. */
    PrestatairesSuccessifsTest() {
        banc.sources.affecter(new PrestataireSiteFinanceVue(relais, sortant, "Saveurs du Nord"), LocalDate.of(2025, 9, 1), PREMIER_JUILLET);
        banc.sources.affecter(new PrestataireSiteFinanceVue(relais, entrant, "Cuisine boréale"), PREMIER_JUILLET, LocalDate.of(2030, 1, 1));
    }

    /** Six premiers mois à {@code premier}, six derniers à {@code second}. */
    private static List<Optional<BigDecimal>> semestres(String premier, String second) {
        List<Optional<BigDecimal>> mois = new ArrayList<>(Collections.nCopies(6, Optional.of(new BigDecimal(premier))));
        mois.addAll(Collections.nCopies(6, Optional.of(new BigDecimal(second))));
        return mois;
    }

    private SaisirBudgetCommande budget(UUID prestataire, List<Optional<BigDecimal>> montants, SaisirBudgetCommande.Periode periode) {
        return new SaisirBudgetCommande(banc.locataire, new SaisirBudgetCommande.Saisie(Optional.of(relais), Optional.of(prestataire),
                Optional.of(2026), montants, Optional.empty(), periode), BudgetsFabrique.AUTEUR);
    }

    private static SaisirBudgetCommande.Periode du(String du, String au) {
        return new SaisirBudgetCommande.Periode(Optional.ofNullable(du).map(LocalDate::parse), Optional.ofNullable(au).map(LocalDate::parse));
    }

    private PeriodeService periodeDe(BudgetCreeVue cree) {
        return banc.registres.charger(banc.locataire, new BudgetId(cree.id())).orElseThrow().affectation().periode();
    }


    @Test
    void doitProposerLaPeriodeDAffectationDuPrestataireSansPeriodeSaisie() {
        // Act
        BudgetCreeVue cree = banc.saisir().traiter(budget(sortant, semestres("3000", "0"), SaisirBudgetCommande.Periode.AFFECTATION));

        // Assert
        assertThat(periodeDe(cree)).isEqualTo(new PeriodeService(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30)));
    }

    @Test
    void doitCompleterParLExerciceUneBorneNonSaisie() {
        // Act
        BudgetCreeVue cree = banc.saisir().traiter(budget(entrant, semestres("0", "6000"), du("2026-07-15", null)));

        // Assert
        assertThat(periodeDe(cree)).isEqualTo(new PeriodeService(LocalDate.of(2026, 7, 15), EXERCICE.au()));
        assertThat(periodeDe(banc.saisir().traiter(budget(sortant, semestres("3000", "0"), du(null, "2026-06-20")))))
                .isEqualTo(new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 20)));
    }

    @Test
    void doitRefuserUnMoisNonNulHorsDeLaPeriode() {
        // Arrange
        SaisirBudgetCommande commande = budget(sortant, BudgetsFabrique.saisies("1000"), SaisirBudgetCommande.Periode.AFFECTATION);

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).contains(new ErreurChamp("montants[6]", RepartitionBudget.MOIS_HORS_PERIODE)));
    }

    @Test
    void doitRefuserUnePeriodeInverseeAvecLesAutresErreurs() {
        // Arrange
        SaisirBudgetCommande commande = budget(sortant, List.of(), du("2026-06-30", "2026-01-01"));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).contains("du", "montants"));
    }

    @Test
    void doitRefuserUnPrestataireQuiNeDessertPasLeSitePendantLaPeriode() {
        // Arrange
        SaisirBudgetCommande commande = budget(entrant, semestres("3000", "0"), du("2026-01-01", "2026-06-30"));

        // Act & Assert
        assertThatThrownBy(() -> banc.saisir().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("prestataireId", SaisirBudgetGestionnaire.PRESTATAIRE_NON_AFFECTE)));
    }

    @Test
    void doitRefuserUnePeriodeQuiChevaucheCelleDUnAutrePrestataire() {
        // Arrange
        banc.saisir().traiter(budget(sortant, semestres("3000", "0"), SaisirBudgetCommande.Periode.AFFECTATION));
        SaisirBudgetCommande chevauchant = budget(entrant, semestres("0", "6000"), du("2026-06-15", "2026-12-31"));

        // Act
        Throwable refus = catchThrowable(() -> banc.saisir().traiter(chevauchant));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("du", PeriodeService.PERIODES_CHEVAUCHANTES)));
        assertThat(periodeDe(banc.saisir().traiter(budget(entrant, semestres("0", "6000"), SaisirBudgetCommande.Periode.AFFECTATION))))
                .isEqualTo(new PeriodeService(PREMIER_JUILLET, EXERCICE.au()));
    }

    private Budget approuve(UUID prestataire, String nom, PeriodeService periode, List<Optional<BigDecimal>> montants) {
        Budget budget = BudgetsFabrique.approuve(banc.locataire, new Budget.Affectation(new SiteId(relais), new Budget.Prestataire(
                new PrestataireId(prestataire), nom), EXERCICE, Devise.CAD, periode), RepartitionBudget.lire(montants));
        banc.registres.ajouter(budget);
        return budget;
    }

    private void inscrire(LocalDate jour, String montant) {
        banc.registres.inscrire(banc.locataire, List.of(BudgetsFabrique.ecriture(banc.locataire,
                new Ecriture.Imputation(new SiteId(relais), jour), NatureEcriture.COMPTE_A_PAYER, montant)));
    }

    private ConsommationVue consommation(Optional<UUID> prestataire) {
        return banc.consommation().traiter(new ConsulterConsommationRequete(banc.locataire, Optional.of(2026),
                new ConsulterConsommationRequete.Filtre(Optional.empty(), prestataire, Optional.of("ANNUELLE"))));
    }

    @Test
    void doitAttribuerChaqueEcritureAuBudgetQuiCouvreSaDateEtPublierLeNonAttribue() {
        // Arrange
        Budget premier = approuve(sortant, "Saveurs du Nord", new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 30)),
                semestres("3000", "0"));
        Budget second = approuve(entrant, "Cuisine boréale", new PeriodeService(LocalDate.of(2026, 7, 15), EXERCICE.au()),
                semestres("0", "6000"));
        inscrire(LocalDate.of(2026, 3, 2), "300");
        inscrire(LocalDate.of(2026, 7, 5), "50");
        inscrire(LocalDate.of(2026, 9, 1), "700");

        // Act
        ConsommationVue vue = consommation(Optional.empty());

        // Assert
        ConsommationVue.SiteConsommationVue site = vue.sites().getFirst();
        assertThat(site.consommation().budgetAnnuel()).isEqualByComparingTo("54000.00");
        assertThat(site.consommation().cumuls().realise()).isEqualByComparingTo("1050.00");
        assertThat(site.budgetId()).contains(second.id().valeur());
        assertThat(site.site().prestataire()).hasValueSatisfying(nomme -> assertThat(nomme.nom()).isEqualTo("Cuisine boréale"));
        assertThat(site.parts().budgets()).extracting(ConsommationVue.PartPrestataireVue::budgetId)
                .containsExactly(premier.id().valeur(), second.id().valeur());
        assertThat(site.parts().budgets()).extracting(part -> part.consommation().cumuls().realise())
                .usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("300"), new BigDecimal("700"));
        assertThat(site.parts().nonAttribue().realise()).isEqualByComparingTo("50");
        assertThat(vue.periodes().getFirst().realise()).isEqualByComparingTo("1050");
    }

    @Test
    void doitLimiterAuPrestataireFiltreSesBudgetsEtLesEcrituresDeSaPeriode() {
        // Arrange
        Budget premier = approuve(sortant, "Saveurs du Nord", new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 30)),
                semestres("3000", "0"));
        approuve(entrant, "Cuisine boréale", new PeriodeService(LocalDate.of(2026, 7, 15), EXERCICE.au()), semestres("0", "6000"));
        inscrire(LocalDate.of(2026, 3, 2), "300");
        inscrire(LocalDate.of(2026, 7, 5), "50");
        inscrire(LocalDate.of(2026, 9, 1), "700");

        // Act
        ConsommationVue vue = consommation(Optional.of(sortant));

        // Assert
        ConsommationVue.SiteConsommationVue site = vue.sites().getFirst();
        assertThat(site.budgetId()).contains(premier.id().valeur());
        assertThat(site.consommation().budgetAnnuel()).isEqualByComparingTo("18000.00");
        assertThat(site.consommation().cumuls().realise()).isEqualByComparingTo("300");
        assertThat(site.parts().budgets()).singleElement().satisfies(part -> assertThat(part.prestataire().nom()).isEqualTo("Saveurs du Nord"));
        assertThat(site.parts().nonAttribue()).isEqualTo(Cumuls.AUCUN);
        assertThat(vue.periodes().getFirst().realise()).isEqualByComparingTo("300");
        assertThat(vue.periodes().getFirst().budget()).isEqualByComparingTo("18000.00");
    }

    @Test
    void doitCompterToutLeSiteSansBudgetMemeFiltreParSonPrestataire() {
        // Arrange
        inscrire(LocalDate.of(2026, 9, 1), "700");

        // Act
        ConsommationVue vue = consommation(Optional.of(entrant));

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.budgetId()).isEmpty();
            assertThat(site.consommation().cumuls().realise()).isEqualByComparingTo("700");
            assertThat(site.parts().budgets()).isEmpty();
        });
    }
}
