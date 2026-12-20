package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.MontantsServis;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutBudget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.EXERCICE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Période de service d'un budget (VF-45 ; ADR 0173) : bornes, recouvrements, répartition des mois partiels et mois hors période. */
class PeriodeServiceTest {

    private static final LocalDate PREMIER_JANVIER = LocalDate.of(2026, 1, 1);
    private static final LocalDate QUINZE_JUIN = LocalDate.of(2026, 6, 15);
    private static final PeriodeService PREMIER_SEMESTRE = new PeriodeService(PREMIER_JANVIER, QUINZE_JUIN);
    private static final PeriodeService SECOND_SEMESTRE = new PeriodeService(LocalDate.of(2026, 6, 16), LocalDate.of(2026, 12, 31));

    private static LocalDate jour(String texte) {
        return LocalDate.parse(texte);
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Arrange
        LocalDate du = jour("2026-03-02");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PeriodeService(du, jour("2026-03-01")));
    }

    @Test
    void doitCouvrirLExerciceEntierSansPeriodeSaisie() {
        // Act
        PeriodeService periode = PeriodeService.exercice(EXERCICE);

        // Assert
        assertThat(periode).isEqualTo(new PeriodeService(PREMIER_JANVIER, jour("2026-12-31")));
        assertThat(periode.jours()).isEqualTo(365);
    }

    @Test
    void doitAccepterUnePeriodeSaisieDansLExercice() {
        // Act
        PeriodeService periode = PeriodeService.dans(EXERCICE, PREMIER_JANVIER, QUINZE_JUIN);

        // Assert
        assertThat(periode).isEqualTo(PREMIER_SEMESTRE);
    }

    @ParameterizedTest
    @CsvSource({"2026-07-01, 2026-06-30", "2025-12-31, 2026-06-30", "2026-01-01, 2027-01-01"})
    void doitNommerLaBorneDuneSaisieInverseeOuHorsExercice(LocalDate du, LocalDate au) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PeriodeService.dans(EXERCICE, du, au))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("du", PeriodeService.PERIODE_INVALIDE));
    }

    @Test
    void doitRendreLaPartieCommuneDUnIntervalle() {
        // Act
        PeriodeService commune = PREMIER_SEMESTRE.inter(jour("2026-06-01"), jour("2026-07-31")).orElseThrow();

        // Assert
        assertThat(commune).isEqualTo(new PeriodeService(jour("2026-06-01"), QUINZE_JUIN));
        assertThat(PREMIER_SEMESTRE.inter(jour("2025-01-01"), jour("2027-01-01"))).contains(PREMIER_SEMESTRE);
        assertThat(PREMIER_SEMESTRE.inter(jour("2026-06-16"), jour("2026-07-31"))).isEmpty();
    }

    @Test
    void doitDireSiDeuxPeriodesSeChevauchent() {
        // Arrange
        PeriodeService dernierJour = new PeriodeService(QUINZE_JUIN, jour("2026-08-01"));
        PeriodeService avant = new PeriodeService(jour("2025-01-01"), jour("2025-12-31"));

        // Act
        boolean disjointes = PREMIER_SEMESTRE.chevauche(SECOND_SEMESTRE);

        // Assert
        assertThat(disjointes).isFalse();
        assertThat(SECOND_SEMESTRE.chevauche(PREMIER_SEMESTRE)).isFalse();
        assertThat(PREMIER_SEMESTRE.chevauche(dernierJour)).isTrue();
        assertThat(PREMIER_SEMESTRE.chevauche(avant)).isFalse();
    }

    @Test
    void doitContenirSesBornes() {
        // Act
        boolean premier = PREMIER_SEMESTRE.contient(PREMIER_JANVIER);

        // Assert
        assertThat(premier).isTrue();
        assertThat(PREMIER_SEMESTRE.contient(QUINZE_JUIN)).isTrue();
        assertThat(PREMIER_SEMESTRE.contient(jour("2025-12-31"))).isFalse();
        assertThat(PREMIER_SEMESTRE.contient(jour("2026-06-16"))).isFalse();
    }

    @Test
    void doitCompterLesJoursCouvertsDUnMois() {
        // Act
        long juin = PREMIER_SEMESTRE.joursDans(YearMonth.of(2026, 6));

        // Assert
        assertThat(juin).isEqualTo(15);
        assertThat(PREMIER_SEMESTRE.joursDans(YearMonth.of(2026, 2))).isEqualTo(28);
        assertThat(PREMIER_SEMESTRE.joursDans(YearMonth.of(2026, 7))).isZero();
    }

    @Test
    void doitRepartirLeMontantDUnMoisPartielSurLesSeulsJoursServis() {
        // Arrange
        RepartitionBudget montants = BudgetsFabrique.mensuel("3000");

        // Act
        BigDecimal semestre = montants.pour(EXERCICE, PREMIER_SEMESTRE, EXERCICE.du(), EXERCICE.au());

        // Assert
        assertThat(semestre).isEqualByComparingTo("18000.00");
        assertThat(montants.pour(EXERCICE, PREMIER_SEMESTRE, jour("2026-06-01"), jour("2026-06-10"))).isEqualByComparingTo("2000.00");
        assertThat(montants.pour(EXERCICE, PREMIER_SEMESTRE, jour("2026-07-01"), jour("2026-07-31"))).isEqualByComparingTo("0.00");
        assertThat(montants.pour(EXERCICE, jour("2026-06-01"), jour("2026-06-15"))).isEqualByComparingTo("1500.00");
    }

    @Test
    void doitNommerChaqueMoisNonNulHorsDeLaPeriode() {
        // Arrange
        RepartitionBudget montants = semestre("1000", "0");

        // Act
        List<ErreurChamp> premier = montants.horsPeriode(EXERCICE, PREMIER_SEMESTRE);

        // Assert
        assertThat(premier).isEmpty();
        assertThat(montants.horsPeriode(EXERCICE, SECOND_SEMESTRE)).containsExactly(
                new ErreurChamp("montants[0]", RepartitionBudget.MOIS_HORS_PERIODE), new ErreurChamp("montants[1]", RepartitionBudget.MOIS_HORS_PERIODE),
                new ErreurChamp("montants[2]", RepartitionBudget.MOIS_HORS_PERIODE), new ErreurChamp("montants[3]", RepartitionBudget.MOIS_HORS_PERIODE),
                new ErreurChamp("montants[4]", RepartitionBudget.MOIS_HORS_PERIODE));
    }

    /** Six premiers mois à {@code premier}, six derniers à {@code second}. */
    private static RepartitionBudget semestre(String premier, String second) {
        List<BigDecimal> mois = new ArrayList<>(Collections.nCopies(6, new BigDecimal(premier)));
        mois.addAll(Collections.nCopies(6, new BigDecimal(second)));
        return new RepartitionBudget(mois);
    }

    @Test
    void doitMesurerDesMontantsServisSurLeurPeriode() {
        // Arrange
        MontantsServis servis = new MontantsServis(BudgetsFabrique.mensuel("3000"), PREMIER_SEMESTRE);

        // Act
        BigDecimal juin = servis.pour(EXERCICE, jour("2026-06-01"), jour("2026-06-30"));

        // Assert
        assertThat(juin).isEqualByComparingTo("3000.00");
        assertThat(servis.annuel()).isEqualByComparingTo("36000.00");
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new MontantsServis(null, PREMIER_SEMESTRE));
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new MontantsServis(servis.montants(), null));
    }

    @Test
    void doitRefuserUneAffectationDontLaPeriodeDebordeDeLExercice() {
        // Arrange
        Budget.Prestataire prestataire = new Budget.Prestataire(new PrestataireId(UUID.randomUUID()), "Cuisine boréale");
        SiteId site = new SiteId(UUID.randomUUID());
        PeriodeService debordante = new PeriodeService(jour("2026-12-01"), jour("2027-01-31"));
        PeriodeService anterieure = new PeriodeService(jour("2025-12-01"), jour("2026-01-31"));

        // Act
        List<Throwable> refus = List.of(debordante, anterieure).stream()
                .map(periode -> catchThrowable(() -> new Budget.Affectation(site, prestataire, EXERCICE, Devise.CAD, periode))).toList();

        // Assert
        assertThat(refus).hasSize(2).allSatisfy(erreur -> assertThat(erreur).isInstanceOf(IllegalArgumentException.class));
    }

    @Test
    void doitRefuserLaSaisieEtLaRevisionDUnMoisHorsDeLaPeriode() {
        // Arrange
        Budget.Affectation semestre = new Budget.Affectation(new SiteId(UUID.randomUUID()), new Budget.Prestataire(
                new PrestataireId(UUID.randomUUID()), "Cuisine boréale"), EXERCICE, Devise.CAD, PREMIER_SEMESTRE);
        Budget.Identite identite = new Budget.Identite(new BudgetId(UUID.randomUUID()), FinanceFabrique.locataire());
        Acte acte = new Acte(BudgetsFabrique.AUTEUR, FinanceFabrique.LE);
        Budget budget = Budget.saisir(identite, semestre, semestre("1000", "0"), acte);
        Modification modification = new Modification(VersionAgregat.INITIALE, BudgetsFabrique.AUTEUR, FinanceFabrique.LE);

        // Act
        Throwable revision = catchThrowable(() -> budget.reviser(semestre("1000", "5"), modification));

        // Assert
        assertThat(revision).isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).hasSize(6));
        assertThat(budget.revisions()).hasSize(1);
        assertThat(catchThrowable(() -> Budget.saisir(identite, semestre, BudgetsFabrique.mensuel("1000"), acte)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).hasSize(6)
                        .contains(new ErreurChamp("montants[6]", RepartitionBudget.MOIS_HORS_PERIODE)));
    }

    @Test
    void doitMesurerUnSiteSurLaSommeDeSesBudgetsChacunSurSaPeriode() {
        // Arrange
        List<MontantsServis> budgets = List.of(new MontantsServis(semestre("3000", "0"), PREMIER_SEMESTRE),
                new MontantsServis(semestre("0", "6000"), SECOND_SEMESTRE));
        ConsommationBudget.Mesure fin = new ConsommationBudget.Mesure(EXERCICE, jour("2026-06-30"), SeuilsBudget.PAR_DEFAUT);

        // Act
        ConsommationBudget.Consommation site = ConsommationBudget.site(budgets, Cumuls.AUCUN, fin);

        // Assert
        assertThat(site.budgetAnnuel()).isEqualByComparingTo("54000.00");
        assertThat(site.budgetAuJour()).isEqualByComparingTo("18000.00");
        assertThat(ConsommationBudget.site(List.of(), Cumuls.AUCUN, fin).statut()).isEqualTo(StatutBudget.SANS_BUDGET);
    }

    @Test
    void doitNeRienCompterAvantLExercice() {
        // Arrange
        ConsommationBudget.Mesure avant = new ConsommationBudget.Mesure(new Exercice(2026), jour("2025-12-31"), SeuilsBudget.PAR_DEFAUT);

        // Act
        ConsommationBudget.Consommation site = ConsommationBudget.site(List.of(new MontantsServis(BudgetsFabrique.mensuel("3000"),
                PREMIER_SEMESTRE)), Cumuls.AUCUN, avant);

        // Assert
        assertThat(site.budgetAuJour()).isEqualByComparingTo("0.00");
    }
}
