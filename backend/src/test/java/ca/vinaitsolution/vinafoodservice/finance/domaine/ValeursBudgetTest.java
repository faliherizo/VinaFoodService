package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ChargeInterneInscrite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.FactureSaisie;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ApprobationBudgetParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DeboursDepasseSolde;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PrevisionnelTropVaste;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionBudgetInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Frequence;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SaisieDebours;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutBudget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.EXERCICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs, événements et exceptions des budgets (VF-22, EF-51 à EF-53 ; ADR 0159, 0160). */
class ValeursBudgetTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 6);

    @ParameterizedTest
    @ValueSource(ints = {1999, 2101})
    void doitRefuserUnExerciceHorsDesAnneesPermises(int annee) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Exercice(annee)).extracting(ValidationEchouee::erreurs)
                .asList().containsExactly(new ErreurChamp("exercice", Exercice.INVALIDE));
    }

    @ParameterizedTest
    @CsvSource({"2025-11-30, 2026-01-01", "2026-06-15, 2026-06-15", "2027-02-01, 2026-12-31"})
    void doitBornerUnJourAuxLimitesDeLExercice(LocalDate jour, LocalDate attendu) {
        // Act
        LocalDate borne = EXERCICE.borner(jour);

        // Assert
        assertThat(borne).isEqualTo(attendu);
    }

    @Test
    void doitSituerUnJourDansSonExercice() {
        // Act
        Exercice exercice = Exercice.de(AUJOURDHUI);

        // Assert
        assertThat(exercice).isEqualTo(EXERCICE);
        assertThat(exercice.contient(AUJOURDHUI)).isTrue();
        assertThat(exercice.contient(LocalDate.of(2027, 1, 1))).isFalse();
    }

    @Test
    void doitDecouperLExerciceEnSemainesIsoBorneesAuxLimitesDeLAnnee() {
        // Act
        List<PeriodeBudget> semaines = Frequence.HEBDOMADAIRE.periodes(EXERCICE);

        // Assert
        assertThat(semaines).hasSize(53);
        assertThat(semaines.getFirst()).isEqualTo(new PeriodeBudget("2026-W01", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 4)));
        assertThat(semaines.get(1)).isEqualTo(new PeriodeBudget("2026-W02", LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 11)));
        assertThat(semaines.getLast()).isEqualTo(new PeriodeBudget("2026-W53", LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31)));
    }

    @Test
    void doitDecouperLExerciceEnQuinzaines() {
        // Act
        List<PeriodeBudget> quinzaines = Frequence.BIMENSUELLE.periodes(EXERCICE);

        // Assert
        assertThat(quinzaines).hasSize(24);
        assertThat(quinzaines.get(2)).isEqualTo(new PeriodeBudget("2026-B03", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 15)));
        assertThat(quinzaines.get(3)).isEqualTo(new PeriodeBudget("2026-B04", LocalDate.of(2026, 2, 16), LocalDate.of(2026, 2, 28)));
    }

    @Test
    void doitDecouperLExerciceEnMois() {
        // Act
        List<PeriodeBudget> mois = Frequence.MENSUELLE.periodes(EXERCICE);

        // Assert
        assertThat(mois).hasSize(12);
        assertThat(mois.get(1)).isEqualTo(new PeriodeBudget("2026-M02", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)));
    }

    @Test
    void doitDecouperLExerciceEnTrimestres() {
        // Act
        List<PeriodeBudget> trimestres = Frequence.TRIMESTRIELLE.periodes(EXERCICE);

        // Assert
        assertThat(trimestres).extracting(PeriodeBudget::code).containsExactly("2026-T1", "2026-T2", "2026-T3", "2026-T4");
        assertThat(trimestres.get(1)).isEqualTo(new PeriodeBudget("2026-T2", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 6, 30)));
    }

    @Test
    void doitPresenterLExerciceEnUneSeulePeriode() {
        // Act
        List<PeriodeBudget> annee = Frequence.ANNUELLE.periodes(EXERCICE);

        // Assert
        assertThat(annee).containsExactly(new PeriodeBudget("2026", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
    }

    @Test
    void doitLireUneFrequenceSansEgardALaCasse() {
        // Act
        Frequence frequence = Frequence.lire(" mensuelle ");

        // Assert
        assertThat(frequence).isEqualTo(Frequence.MENSUELLE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"PAR_QUART"})
    void doitRefuserUneFrequenceInconnue(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Frequence.lire(code)).extracting(ValidationEchouee::erreurs)
                .asList().containsExactly(new ErreurChamp("frequence", Frequence.INVALIDE));
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PeriodeBudget("2026", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void doitRefuserUneRepartitionQuiNAPasDouzeMois() {
        // Arrange
        List<Optional<BigDecimal>> onze = Collections.nCopies(11, Optional.of(q("1")));

        // Act
        List<ErreurChamp> erreurs = RepartitionBudget.verifier(onze);

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("montants", RepartitionBudget.MONTANTS_INVALIDES));
    }

    @Test
    void doitNommerChaqueMoisInvalideParSonRang() {
        // Arrange
        List<Optional<BigDecimal>> saisies = new ArrayList<>(Collections.nCopies(12, Optional.of(q("10"))));
        saisies.set(0, Optional.empty());
        saisies.set(1, Optional.of(q("-1")));
        saisies.set(2, Optional.of(q("1.005")));
        saisies.set(3, Optional.of(q("100000000.01")));
        saisies.set(4, Optional.of(q("100000000")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> RepartitionBudget.lire(saisies))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("montants[0]", RepartitionBudget.MONTANT_INVALIDE),
                        new ErreurChamp("montants[1]", RepartitionBudget.MONTANT_INVALIDE),
                        new ErreurChamp("montants[2]", RepartitionBudget.MONTANT_INVALIDE),
                        new ErreurChamp("montants[3]", RepartitionBudget.MONTANT_INVALIDE));
    }

    @Test
    void doitRefuserDeConstruireUneRepartitionInvalide() {
        // Arrange
        List<BigDecimal> mois = Collections.nCopies(12, q("-5"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new RepartitionBudget(mois));
    }

    @Test
    void doitLireUneRepartitionValideEtEnFaireLaSommeAnnuelle() {
        // Arrange
        List<Optional<BigDecimal>> saisies = Collections.nCopies(12, Optional.of(q("10000.5")));

        // Act
        RepartitionBudget repartition = RepartitionBudget.lire(saisies);

        // Assert
        assertThat(repartition.annuel()).isEqualByComparingTo("120006.00");
        assertThat(repartition.mois().getFirst()).isEqualTo(q("10000.50"));
    }

    @Test
    void doitProraterLeBudgetAuxJoursDUnePeriode() {
        // Arrange
        RepartitionBudget repartition = RepartitionBudget.lire(Collections.nCopies(12, Optional.of(q("3100"))));

        // Act
        BigDecimal budget = repartition.pour(EXERCICE, LocalDate.of(2026, 1, 17), LocalDate.of(2026, 2, 14));

        // Assert
        assertThat(budget).isEqualTo(q("3050.00"));
    }

    @Test
    void doitAccepterDesSeuilsBornesEtLesMettreAuCent() {
        // Act
        SeuilsBudget seuils = new SeuilsBudget(q("0"), q("100"));

        // Assert
        assertThat(seuils.avertissement()).isEqualTo(q("0.00"));
        assertThat(seuils.critique()).isEqualTo(q("100.00"));
    }

    static Stream<Supplier<SeuilsBudget>> seuilsInvalides() {
        return Stream.of(() -> new SeuilsBudget(null, null), () -> new SeuilsBudget(q("-1"), q("101")),
                () -> new SeuilsBudget(q("5.001"), q("10.001")), () -> new SeuilsBudget(q("101"), q("100.5")));
    }

    @ParameterizedTest
    @MethodSource("seuilsInvalides")
    void doitRefuserDesSeuilsHorsDeZeroACent(Supplier<SeuilsBudget> seuils) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(seuils::get).extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("seuilAvertissement", SeuilsBudget.INVALIDE), new ErreurChamp("seuilCritique",
                        SeuilsBudget.INVALIDE));
    }

    @Test
    void doitNommerSeulLeSeuilDAvertissementAbsent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilsBudget(null, q("10")))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("seuilAvertissement", SeuilsBudget.INVALIDE));
    }

    @Test
    void doitRefuserUnSeuilCritiqueInferieurAuSeuilDAvertissement() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilsBudget(q("10"), q("5")))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("seuilCritique", SeuilsBudget.INVALIDE));
    }

    @ParameterizedTest
    @CsvSource({"'', CONFORME", "-20, CONFORME", "4.9, CONFORME", "5, AVERTISSEMENT", "9.9, AVERTISSEMENT", "10, CRITIQUE"})
    void doitStatuerLEcartSelonLesSeuils(String ecart, StatutBudget attendu) {
        // Arrange
        Optional<BigDecimal> mesure = Optional.of(ecart).filter(texte -> !texte.isEmpty()).map(BigDecimal::new);

        // Act
        StatutBudget statut = SeuilsBudget.PAR_DEFAUT.statut(mesure);

        // Assert
        assertThat(statut).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"ENGAGEMENT, true, false, 0", "COMPTE_A_PAYER, false, true, 1", "DEBOURS, false, false, -1",
            "CHARGE_INTERNE, false, true, 0", "AJUSTEMENT, false, true, 1"})
    void doitClasserChaqueNatureDEcriture(NatureEcriture nature, boolean estEngagement, boolean estRealise, int sensAPayer) {
        // Act
        int sens = nature.sensAPayer();

        // Assert
        assertThat(sens).isEqualTo(sensAPayer);
        assertThat(nature.estEngagement()).isEqualTo(estEngagement);
        assertThat(nature.estRealise()).isEqualTo(estRealise);
    }

    @Test
    void doitCumulerLesEcrituresSelonLeurNature() {
        // Arrange
        Cumuls cumuls = Cumuls.AUCUN.plus(NatureEcriture.ENGAGEMENT, q("264")).plus(NatureEcriture.COMPTE_A_PAYER, q("276"))
                .plus(NatureEcriture.AJUSTEMENT, q("-12")).plus(NatureEcriture.CHARGE_INTERNE, q("9"));

        // Act
        Cumuls total = cumuls.plus(Cumuls.AUCUN.plus(NatureEcriture.DEBOURS, q("100")));

        // Assert
        assertThat(total).isEqualTo(new Cumuls(q("264.00"), q("273.00"), q("164.00"), q("100.00")));
    }

    @Test
    void doitLireUnDeboursValideEtEpurerSaReference() {
        // Arrange
        SaisieDebours.Brute brute = new SaisieDebours.Brute(Optional.of(AUJOURDHUI), Optional.of(q("120.5")), Optional.of("  CHQ-1 "),
                AUJOURDHUI);

        // Act
        SaisieDebours saisie = SaisieDebours.lire(brute);

        // Assert
        assertThat(saisie).isEqualTo(new SaisieDebours(AUJOURDHUI, q("120.5"), Optional.of("CHQ-1")));
    }

    @Test
    void doitIgnorerUneReferenceDeDeboursVide() {
        // Arrange
        SaisieDebours.Brute brute = new SaisieDebours.Brute(Optional.of(AUJOURDHUI), Optional.of(q("1")), Optional.of("   "), AUJOURDHUI);

        // Act
        SaisieDebours saisie = SaisieDebours.lire(brute);

        // Assert
        assertThat(saisie.reference()).isEmpty();
    }

    @Test
    void doitNommerChaqueChampInvalideDUnDebours() {
        // Arrange
        SaisieDebours.Brute brute = new SaisieDebours.Brute(Optional.of(AUJOURDHUI.plusDays(1)), Optional.of(q("0")),
                Optional.of("R".repeat(41)), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> SaisieDebours.lire(brute)).extracting(ValidationEchouee::erreurs)
                .asList().containsExactly(new ErreurChamp("date", SaisieDebours.DATE_INVALIDE),
                        new ErreurChamp("montant", SaisieDebours.MONTANT_INVALIDE),
                        new ErreurChamp("reference", SaisieDebours.REFERENCE_INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10000000.01", "1.001"})
    void doitRefuserUnDeboursTropEleveOuAuDelaDuCent(String montant) {
        // Arrange
        SaisieDebours.Brute brute = new SaisieDebours.Brute(Optional.empty(), Optional.of(q(montant)), Optional.empty(), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> SaisieDebours.lire(brute)).extracting(ValidationEchouee::erreurs)
                .asList().containsExactly(new ErreurChamp("date", SaisieDebours.DATE_INVALIDE),
                        new ErreurChamp("montant", SaisieDebours.MONTANT_INVALIDE));
    }

    @Test
    void doitMettreAuCentUnPrevisionnelSaisi() {
        // Act
        PrevisionnelSaisi saisi = new PrevisionnelSaisi(FinanceFabrique.site(), SemaineIso.de(AUJOURDHUI), q("64000"),
                new Acte(FinanceFabrique.GERANT, FinanceFabrique.LE), Optional.empty());

        // Assert
        assertThat(saisi.montant()).isEqualTo(q("64000.00"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-1", "10000000.01", "1.001"})
    void doitRefuserUnPrevisionnelHorsBornes(BigDecimal montant) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PrevisionnelSaisi.exiger(Optional.ofNullable(montant)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("montant", PrevisionnelSaisi.MONTANT_INVALIDE));
    }

    @Test
    void doitCalculerLeSoldeDUneFacture() {
        // Arrange
        SoldeFacture facture = new SoldeFacture("F-2026-0001", FinanceFabrique.site(), Devise.CAD, q("276.00"), q("100.00"));

        // Act
        BigDecimal solde = facture.solde();

        // Assert
        assertThat(solde).isEqualTo(q("176.00"));
    }

    @Test
    void doitPublierLesPermissionsDesBudgets() {
        // Act
        List<String> codes = Stream.of(PermissionBudget.values()).map(PermissionBudget::code).toList();

        // Assert
        assertThat(codes).containsExactly("finance.budget.lire", "finance.budget.saisir", "finance.budget.approuver",
                "finance.previsionnel.saisir");
    }

    @Test
    void doitPorterLeTenantDansLesEvenementsDeLaFinance() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        UUID transfert = UUID.randomUUID();

        // Act
        ChargeInterneInscrite charge = new ChargeInterneInscrite(locataire, transfert, "T-2026-0001",
                new ChargeInterneInscrite.Sites(UUID.randomUUID(), UUID.randomUUID()), q("9.00"), Instant.EPOCH);

        // Assert
        assertThat(charge.locataire()).isEqualTo(locataire);
        assertThat(new FactureSaisie(locataire, UUID.randomUUID(), transfert, new FactureSaisie.Piece("F-1", AUJOURDHUI)).locataire())
                .isEqualTo(locataire);
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(Arguments.of(new ApprobationBudgetParLAuteur(), ConflitMetier.class,
                        ApprobationBudgetParLAuteur.CODE),
                Arguments.of(new BudgetDejaSaisi(), ConflitMetier.class, BudgetDejaSaisi.CODE),
                Arguments.of(new TransitionBudgetInvalide(), ConflitMetier.class,
                        TransitionBudgetInvalide.CODE),
                Arguments.of(new DeboursDepasseSolde(), ConflitMetier.class, DeboursDepasseSolde.CODE),
                Arguments.of(new BudgetIntrouvable(), RessourceIntrouvable.class, BudgetIntrouvable.CODE),
                Arguments.of(new BudgetHorsPortee(), AccesInterdit.class, BudgetHorsPortee.CODE),
                Arguments.of(new PrevisionnelTropVaste(), RegleMetierViolee.class,
                        PrevisionnelTropVaste.CODE));
    }

    @ParameterizedTest
    @MethodSource("exceptions")
    void doitTraduireChaqueRefusDesBudgetsEnSonCode(ExceptionMetier exception, Class<?> famille, String code) {
        // Act
        String porte = exception.code();

        // Assert
        assertThat(porte).isEqualTo(code);
        assertThat(exception).isInstanceOf(famille);
    }
}
