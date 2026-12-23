package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ApprouverBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReviserBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirPrevisionnelCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ConsulterConsommationRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireBudgetRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerComptesAPayerRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerBudgetsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerEcrituresRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.PrevisionnelHebdomadaireRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesBudgetsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelHebdomadaireVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesBudgetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancBudgets;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.EXERCICE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Part du budget du prestataire (VF-75 ; ADR 0195) : une personne rattachée à un prestataire ne voit, sur un site qu'il partage avec
 * un prédécesseur, que ses budgets et les écritures que leurs périodes couvrent ; jamais la part de l'autre.
 */
class PartDuPrestataireTest {

    private static final LocalDate PREMIER_JUILLET = LocalDate.of(2026, 7, 1);
    private static final Pagination PREMIERE_PAGE = new Pagination(1, 20);

    private final BancBudgets banc = new BancBudgets();
    private final UUID relais = banc.sources.site("RELAIS");
    private final UUID sortant = UUID.randomUUID();
    private final UUID entrant = UUID.randomUUID();

    /** Le sortant dessert le relais jusqu'au 1er juillet exclu, l'entrant à partir du 1er juillet ; la personne est de l'entrant. */
    PartDuPrestataireTest() {
        banc.sources.affecter(new PrestataireSiteFinanceVue(relais, sortant, "Saveurs du Nord"), LocalDate.of(2025, 9, 1), PREMIER_JUILLET);
        banc.sources.affecter(new PrestataireSiteFinanceVue(relais, entrant, "Cuisine boréale"), PREMIER_JUILLET, LocalDate.of(2030, 1, 1));
    }

    private void rattacherALEntrant() {
        banc.restreindre(PermissionBudget.LIRE, relais);
        banc.rattacherAuPrestataire(entrant);
    }

    private static List<Optional<BigDecimal>> semestres(String premier, String second) {
        List<Optional<BigDecimal>> mois = new ArrayList<>(Collections.nCopies(6, Optional.of(new BigDecimal(premier))));
        mois.addAll(Collections.nCopies(6, Optional.of(new BigDecimal(second))));
        return mois;
    }

    private Budget approuve(UUID prestataire, PeriodeService periode, String premier, String second) {
        Budget budget = BudgetsFabrique.approuve(banc.locataire, new Budget.Affectation(new SiteId(relais), new Budget.Prestataire(
                new PrestataireId(prestataire), "Prestataire " + prestataire), EXERCICE, Devise.CAD, periode),
                BudgetsFabrique.semestres(premier, second));
        banc.registres.ajouter(budget);
        return budget;
    }

    private Budget budgetDuSortant() {
        return approuve(sortant, new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 30)), "3000", "0");
    }

    private Budget budgetDeLEntrant() {
        return approuve(entrant, new PeriodeService(PREMIER_JUILLET, EXERCICE.au()), "0", "6000");
    }

    private Ecriture inscrire(UUID site, LocalDate jour, String montant) {
        Ecriture ecriture = BudgetsFabrique.ecriture(banc.locataire, new Ecriture.Imputation(new SiteId(site), jour),
                NatureEcriture.COMPTE_A_PAYER, montant);
        banc.registres.inscrire(banc.locataire, List.of(ecriture));
        return ecriture;
    }

    private void saisirPrevisionnel(String semaine, String montant, String auteur) {
        banc.saisirPrevisionnel().traiter(new SaisirPrevisionnelCommande(banc.locataire, relais, semaine, Optional.of(new BigDecimal(montant)),
                new Acteur(auteur)));
    }

    private ConsommationVue consommation(Optional<UUID> prestataire) {
        return banc.consommation().traiter(new ConsulterConsommationRequete(banc.locataire, Optional.of(2026),
                new ConsulterConsommationRequete.Filtre(Optional.empty(), prestataire, Optional.of("ANNUELLE"))));
    }

    @Test
    void doitNeListerQueLesBudgetsDuPrestataireRattache() {
        // Arrange
        budgetDuSortant();
        Budget sien = budgetDeLEntrant();
        rattacherALEntrant();

        // Act
        Page<BudgetVue> page = banc.lister().traiter(new ListerBudgetsRequete(banc.locataire, new ListerBudgetsRequete.Filtre(
                Optional.empty(), Optional.empty(), Optional.empty()), PREMIERE_PAGE));

        // Assert
        assertThat(page.elements()).extracting(BudgetVue::id).containsExactly(sien.id().valeur());
    }

    @Test
    void doitTaireLeBudgetDUnAutrePrestataireDuMemeSite() {
        // Arrange
        Budget autre = budgetDuSortant();
        rattacherALEntrant();

        // Act
        Optional<BudgetDetailVue> lu = banc.lire().traiter(new LireBudgetRequete(banc.locataire, autre.id().valeur()));

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    void doitLireSonPropreBudget() {
        // Arrange
        Budget sien = budgetDeLEntrant();
        rattacherALEntrant();

        // Act
        Optional<BudgetDetailVue> lu = banc.lire().traiter(new LireBudgetRequete(banc.locataire, sien.id().valeur()));

        // Assert
        assertThat(lu).hasValueSatisfying(detail -> assertThat(detail.budget().id()).isEqualTo(sien.id().valeur()));
    }

    @Test
    void doitRendreIntrouvableAApprouverLeBudgetDUnAutrePrestataire() {
        // Arrange
        Budget autre = BudgetsFabrique.brouillon(banc.locataire, new SiteId(relais));
        banc.registres.ajouter(autre);
        rattacherALEntrant();
        ApprouverBudgetCommande commande = new ApprouverBudgetCommande(banc.locataire, autre.id().valeur(), VersionAgregat.INITIALE,
                BudgetsFabrique.APPROBATEUR);

        // Act
        Throwable refus = catchThrowable(() -> banc.approuver().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(BudgetIntrouvable.class);
    }

    @Test
    void doitRendreIntrouvableAReviserLeBudgetDUnAutrePrestataire() {
        // Arrange
        Budget autre = budgetDuSortant();
        rattacherALEntrant();
        ReviserBudgetCommande commande = new ReviserBudgetCommande(banc.locataire, autre.id().valeur(), VersionAgregat.INITIALE,
                semestres("4000", "0"), BudgetsFabrique.AUTEUR);

        // Act
        Throwable refus = catchThrowable(() -> banc.reviser().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(BudgetIntrouvable.class);
    }

    @Test
    void doitNeRienLivrerSansPartDuBudgetMemeAvecUnePorteeSurToutLeTenant() {
        // Arrange
        Budget budget = budgetDeLEntrant();
        inscrire(relais, LocalDate.of(2026, 9, 1), "700");
        banc.sansPart();

        // Act
        List<Throwable> refus = lecturesDuBudget(budget);

        // Assert
        assertThat(refus).hasSize(7).allMatch(BudgetHorsPortee.class::isInstance);
    }

    @Test
    void doitRefuserLesLecturesDuBudgetSansPermissionsResolues() {
        // Arrange
        Budget budget = budgetDeLEntrant();
        banc.sansPermissions();

        // Act
        List<Throwable> refus = lecturesDuBudget(budget);

        // Assert
        assertThat(refus).hasSize(7).allMatch(BudgetHorsPortee.class::isInstance);
    }

    @Test
    void doitRendreIntrouvableLApprobationDuBudgetSansPermissionsResolues() {
        // Arrange
        Budget budget = budgetDeLEntrant();
        banc.sansPermissions();
        ApprouverBudgetCommande commande = new ApprouverBudgetCommande(banc.locataire, budget.id().valeur(), VersionAgregat.INITIALE,
                BudgetsFabrique.APPROBATEUR);

        // Act
        Throwable refus = catchThrowable(() -> banc.approuver().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(BudgetIntrouvable.class);
    }

    /** Liste, détail, journal, comptes à payer, consommation, prévisionnel et références : chacune lue sans rien attendre. */
    private List<Throwable> lecturesDuBudget(Budget budget) {
        ListerEcrituresRequete.Filtre exercice = new ListerEcrituresRequete.Filtre(Optional.of(2026), Optional.empty(), Optional.empty());
        return List.of(
                catchThrowable(() -> banc.lister().traiter(new ListerBudgetsRequete(banc.locataire, new ListerBudgetsRequete.Filtre(
                        Optional.empty(), Optional.empty(), Optional.empty()), PREMIERE_PAGE))),
                catchThrowable(() -> banc.lire().traiter(new LireBudgetRequete(banc.locataire, budget.id().valeur()))),
                catchThrowable(() -> banc.ecritures().traiter(new ListerEcrituresRequete(banc.locataire, exercice, PREMIERE_PAGE))),
                catchThrowable(() -> banc.ecritures().traiter(new ListerComptesAPayerRequete(banc.locataire, exercice, PREMIERE_PAGE))),
                catchThrowable(() -> consommation(Optional.empty())),
                catchThrowable(() -> banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire, Optional.of("2026-W36"),
                        Optional.empty()))),
                catchThrowable(() -> banc.references().traiter(new ReferencesBudgetsRequete(banc.locataire))));
    }

    @Test
    void doitRefuserDeSaisirUnBudgetPourUnAutrePrestataire() {
        // Arrange
        rattacherALEntrant();
        SaisirBudgetCommande commande = new SaisirBudgetCommande(banc.locataire, new SaisirBudgetCommande.Saisie(Optional.of(relais),
                Optional.of(sortant), Optional.of(2026), semestres("3000", "0"), Optional.empty(), SaisirBudgetCommande.Periode.AFFECTATION),
                BudgetsFabrique.AUTEUR);

        // Act
        Throwable refus = catchThrowable(() -> banc.saisir().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                .containsExactly(new ErreurChamp("prestataireId", SaisirBudgetGestionnaire.PRESTATAIRE_NON_AFFECTE)));
    }

    @Test
    void doitMesurerLaConsommationSurLaSeulePartDuPrestataireRattache() {
        // Arrange
        budgetDuSortant();
        Budget sien = budgetDeLEntrant();
        inscrire(relais, LocalDate.of(2026, 3, 2), "300");
        inscrire(relais, LocalDate.of(2026, 9, 1), "700");
        rattacherALEntrant();

        // Act
        ConsommationVue vue = consommation(Optional.empty());

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.budgetId()).contains(sien.id().valeur());
            assertThat(site.consommation().budgetAnnuel()).isEqualByComparingTo("36000.00");
            assertThat(site.consommation().cumuls().realise()).isEqualByComparingTo("700");
            assertThat(site.parts().budgets()).extracting(ConsommationVue.PartPrestataireVue::budgetId).containsExactly(sien.id().valeur());
            assertThat(site.parts().nonAttribue()).isEqualTo(Cumuls.AUCUN);
        });
        assertThat(vue.periodes().getFirst().realise()).isEqualByComparingTo("700");
        assertThat(vue.periodes().getFirst().budget()).isEqualByComparingTo("36000.00");
    }

    @Test
    void doitNeCompterAucuneEcritureSurUnSiteOuLePrestataireRattacheNAAucunBudget() {
        // Arrange
        budgetDuSortant();
        inscrire(relais, LocalDate.of(2026, 3, 2), "300");
        inscrire(relais, LocalDate.of(2026, 9, 1), "700");
        rattacherALEntrant();

        // Act
        ConsommationVue vue = consommation(Optional.empty());

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.budgetId()).isEmpty();
            assertThat(site.consommation().cumuls()).isEqualTo(Cumuls.AUCUN);
            assertThat(site.parts().budgets()).isEmpty();
        });
        assertThat(vue.periodes().getFirst().realise()).isEqualByComparingTo("0");
    }

    @Test
    void doitNeRetenirAucunSiteQuandLeFiltreDesigneUnAutrePrestataire() {
        // Arrange
        budgetDuSortant();
        budgetDeLEntrant();
        rattacherALEntrant();

        // Act
        ConsommationVue vue = consommation(Optional.of(sortant));

        // Assert
        assertThat(vue.sites()).isEmpty();
    }

    @Test
    void doitAccepterLeFiltreQuiDesigneLePrestataireRattache() {
        // Arrange
        Budget sien = budgetDeLEntrant();
        rattacherALEntrant();

        // Act
        ConsommationVue vue = consommation(Optional.of(entrant));

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> assertThat(site.budgetId()).contains(sien.id().valeur()));
    }

    @Test
    void doitNeListerQueLesEcrituresDesPeriodesDuPrestataireRattache() {
        // Arrange
        budgetDuSortant();
        budgetDeLEntrant();
        inscrire(relais, LocalDate.of(2026, 3, 2), "300");
        Ecriture sienne = inscrire(relais, LocalDate.of(2026, 9, 1), "700");
        rattacherALEntrant();

        // Act
        Page<EcritureVue> page = banc.ecritures().traiter(new ListerEcrituresRequete(banc.locataire, new ListerEcrituresRequete.Filtre(
                Optional.of(2026), Optional.empty(), Optional.empty()), PREMIERE_PAGE));

        // Assert
        assertThat(page.elements()).extracting(EcritureVue::id).containsExactly(sienne.id().valeur());
    }

    @Test
    void doitNeCompterAuPrevisionnelQueLeRealiseDesJoursCouvertsParSesBudgets() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        banc.sources.affecter(new PrestataireSiteFinanceVue(camp, entrant, "Cuisine boréale"), LocalDate.of(2026, 1, 1),
                LocalDate.of(2030, 1, 1));
        budgetDuSortant();
        budgetDeLEntrant();
        inscrire(relais, LocalDate.of(2026, 6, 30), "200");
        inscrire(relais, PREMIER_JUILLET, "70");
        inscrire(camp, PREMIER_JUILLET, "5");
        banc.restreindre(PermissionBudget.LIRE, relais, camp);
        banc.rattacherAuPrestataire(entrant);

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().montants().realise()).isEqualByComparingTo("70");
    }

    @Test
    void doitNeMontrerAuPrestataireEntrantQueSaSaisieDeLaSemaineDeTransition() {
        // Arrange
        saisirLaSemaineDeTransition();
        rattacherALEntrant();

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().saisi()).contains(new BigDecimal("400.00"));
    }

    @Test
    void doitNeMontrerAuPrestataireSortantQueSaSaisieDeLaSemaineDeTransition() {
        // Arrange
        saisirLaSemaineDeTransition();
        banc.rattacherAuPrestataire(sortant);

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().saisi()).contains(new BigDecimal("900.00"));
    }

    @Test
    void doitMontrerAuDonneurDOrdreLaSommeDesSaisiesDesPrestatairesDeLaSemaineDeTransition() {
        // Arrange
        saisirLaSemaineDeTransition();
        banc.donneurDOrdre();

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().saisi()).contains(new BigDecimal("1300.00"));
    }

    @Test
    void doitRetenirLaSaisieDuDonneurDOrdrePlusRecenteQueCellesDesPrestataires() {
        // Arrange
        saisirLaSemaineDeTransition();
        banc.horloge.avancer(Duration.ofMinutes(1));
        banc.donneurDOrdre();
        saisirPrevisionnel("2026-W27", "1000", "conseiller");

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().saisi()).contains(new BigDecimal("1000.00"));
    }

    @Test
    void doitRetenirLesSaisiesDesPrestatairesPlusRecentesQueCelleDuDonneurDOrdre() {
        // Arrange
        banc.donneurDOrdre();
        saisirPrevisionnel("2026-W27", "1000", "conseiller");
        banc.horloge.avancer(Duration.ofMinutes(1));
        saisirLaSemaineDeTransition();
        banc.donneurDOrdre();

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().saisi()).contains(new BigDecimal("1300.00"));
    }

    /** Semaine 27 : 900 $ saisis par le gérant du prestataire sortant, puis, une minute après, 400 $ par celui de l'entrant. */
    private void saisirLaSemaineDeTransition() {
        banc.rattacherAuPrestataire(sortant);
        saisirPrevisionnel("2026-W27", "900", "gerant-sortant");
        banc.horloge.avancer(Duration.ofMinutes(1));
        rattacherALEntrant();
        saisirPrevisionnel("2026-W27", "400", "gerant-entrant");
    }

    @Test
    void doitRendreIntrouvableAuPrestataireLaSaisieDUneSemaineOuIlNeDessertPasLeSite() {
        // Arrange
        rattacherALEntrant();
        SaisirPrevisionnelCommande commande = new SaisirPrevisionnelCommande(banc.locataire, relais, "2026-W25",
                Optional.of(new BigDecimal("900")), new Acteur("gerant-entrant"));

        // Act
        Throwable refus = catchThrowable(() -> banc.saisirPrevisionnel().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitMontrerAuPrevisionnelSaPropreSaisieMemeSansBudget() {
        // Arrange
        rattacherALEntrant();
        saisirPrevisionnel("2026-W27", "400", "gerant-entrant");

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines().getLast().saisi()).contains(new BigDecimal("400.00"));
        assertThat(vue.semaines().getLast().montants().realise()).isEqualByComparingTo("0");
    }

    @Test
    void doitNeNommerQueLePrestataireRattacheDansLesReferences() {
        // Arrange
        UUID voisin = UUID.randomUUID();
        banc.sources.affecter(new PrestataireSiteFinanceVue(relais, voisin, "Traiteur voisin"), LocalDate.of(2026, 1, 1),
                LocalDate.of(2030, 1, 1));
        rattacherALEntrant();

        // Act
        ReferencesBudgetsVue references = banc.references().traiter(new ReferencesBudgetsRequete(banc.locataire));

        // Assert
        assertThat(references.prestataires()).extracting(PrestataireSiteFinanceVue::prestataireId).containsExactly(entrant);
        assertThat(references.sites()).singleElement().satisfies(site -> assertThat(site.prestataire())
                .hasValueSatisfying(prestataire -> assertThat(prestataire.prestataireId()).isEqualTo(entrant)));
    }

    @Test
    void doitTaireUnBudgetHorsDeLaPorteeMemeAuPrestataireRattache() {
        // Arrange
        Budget horsPortee = BudgetsFabrique.brouillon(banc.locataire, new SiteId(banc.sources.site("CAMP")));
        banc.registres.ajouter(horsPortee);
        rattacherALEntrant();

        // Act
        Optional<BudgetDetailVue> lu = banc.lire().traiter(new LireBudgetRequete(banc.locataire, horsPortee.id().valeur()));

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    void doitRendreIntrouvableAApprouverUnBudgetHorsDeLaPortee() {
        // Arrange
        Budget horsPortee = BudgetsFabrique.brouillon(banc.locataire, new SiteId(banc.sources.site("CAMP")));
        banc.registres.ajouter(horsPortee);
        rattacherALEntrant();
        banc.restreindre(PermissionBudget.APPROUVER, relais);
        ApprouverBudgetCommande commande = new ApprouverBudgetCommande(banc.locataire, horsPortee.id().valeur(), VersionAgregat.INITIALE,
                BudgetsFabrique.APPROBATEUR);

        // Act
        Throwable refus = catchThrowable(() -> banc.approuver().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(BudgetIntrouvable.class);
    }

    @Test
    void doitNeRienMontrerAuPrevisionnelDUnPrestataireRattacheSansAucunSiteDuTenantEnPortee() {
        // Arrange
        budgetDeLEntrant();
        inscrire(relais, PREMIER_JUILLET, "70");
        banc.restreindre(PermissionBudget.LIRE, UUID.randomUUID());
        banc.rattacherAuPrestataire(entrant);

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W27"), Optional.empty()));

        // Assert
        assertThat(vue.semaines()).allSatisfy(semaine -> {
            assertThat(semaine.montants().realise()).isEqualByComparingTo("0");
            assertThat(semaine.saisi()).isEmpty();
        });
    }

    @Test
    void doitGarderAuDonneurDOrdreLaVueDuSiteEntier() {
        // Arrange
        budgetDuSortant();
        budgetDeLEntrant();
        inscrire(relais, LocalDate.of(2026, 3, 2), "300");
        inscrire(relais, LocalDate.of(2026, 9, 1), "700");

        // Act
        ConsommationVue vue = consommation(Optional.empty());

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.consommation().cumuls().realise()).isEqualByComparingTo("1000");
            assertThat(site.parts().budgets()).hasSize(2);
        });
    }
}
