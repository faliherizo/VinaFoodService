package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.AjouterTauxChangeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerAchatCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.InscrireEcrituresCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresFinanceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.AjouterTauxChangeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerTauxChangeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerTauxChangeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DeviseNonTenue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancBudgets;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancFinance;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.TauxChangeMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Devise de tenue, référentiel des taux de change et écritures tenues dans cette devise (VF-44, EF-51, EF-52 ; ADR 0172). */
class DevisesTenueTest {

    private static final Acteur ADMIN = new Acteur("admin@exemple.test");
    private static final LocalDate MARS = LocalDate.of(2026, 3, 1);

    private final BancFinance finance = new BancFinance();
    private final BancBudgets budgets = new BancBudgets();
    private final TauxChangeMemoire taux = new TauxChangeMemoire();
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-03-02T15:00:00Z"));

    private AjouterTauxChangeGestionnaire ajouter() {
        return new AjouterTauxChangeGestionnaire(taux, new DeviseTenue(finance.registres), horloge, UUID::randomUUID);
    }

    private static AjouterTauxChangeCommande ajout(BancFinance banc, String devise, LocalDate date, String valeur) {
        return new AjouterTauxChangeCommande(banc.locataire, Optional.ofNullable(devise), Optional.ofNullable(date),
                Optional.ofNullable(valeur).map(BigDecimal::new), ADMIN);
    }

    private RemplacerParametresFinanceCommande devise(String code, long versionLue) {
        return new RemplacerParametresFinanceCommande(finance.locataire, new VersionAgregat(versionLue),
                new RemplacerParametresFinanceCommande.Reglages(Optional.empty(), Optional.ofNullable(code)), ADMIN);
    }

    @Test
    void doitAjouterPuisListerLesTauxDuTenantVersSaDeviseDeTenue() {
        // Arrange
        AjouterTauxChangeGestionnaire gestionnaire = ajouter();
        gestionnaire.traiter(ajout(finance, "EUR", MARS.plusDays(1), "1.5"));

        // Act
        TauxChangeCreeVue cree = gestionnaire.traiter(ajout(finance, "USD", MARS, "1.35"));

        // Assert
        Page<TauxChangeVue> usd = new ListerTauxChangeGestionnaire(taux).traiter(new ListerTauxChangeRequete(finance.locataire,
                Optional.of("USD"), new Pagination(1, 20)));
        assertThat(usd.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(cree.id());
            assertThat(vue.taux()).isEqualByComparingTo("1.35");
            assertThat(vue.source()).isEqualTo("SAISIE");
            assertThat(vue.ajoutePar()).isEqualTo(ADMIN.sujet());
            assertThat(vue.ajouteLe()).isEqualTo(horloge.maintenant());
        });
        assertThat(new ListerTauxChangeGestionnaire(taux).traiter(new ListerTauxChangeRequete(finance.locataire, Optional.empty(),
                new Pagination(1, 20))).total()).isEqualTo(2);
    }

    @Test
    void doitRefuserUnTauxDeLaDeviseDeTenueDuTenantEtUneDeviseDeFiltreMalFormee() {
        // Arrange
        finance.remplacerParametres().traiter(devise("USD", 0));

        // Act
        Throwable tenue = catchThrowable(() -> ajouter().traiter(ajout(finance, "USD", MARS, "1.35")));

        // Assert
        assertThat(tenue).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("devise", TauxChange.DEVISE_TENUE)));
        assertThat(ajouter().traiter(ajout(finance, "CAD", MARS, "0.74")).id()).isNotNull();
        assertThat(catchThrowable(() -> new ListerTauxChangeGestionnaire(taux).traiter(new ListerTauxChangeRequete(finance.locataire,
                Optional.of("usd"), new Pagination(1, 20))))).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("devise", Devise.INVALIDE)));
    }

    @Test
    void doitChangerLaDeviseDeTenueTantQueLeTenantNAAucunePieceEtGarderLaDeviseSansDeviseSaisie() {
        // Arrange
        finance.remplacerParametres().traiter(devise("USD", 0));

        // Act
        finance.remplacerParametres().traiter(new RemplacerParametresFinanceCommande(finance.locataire, new VersionAgregat(1),
                new RemplacerParametresFinanceCommande.Reglages(Optional.of(new BigDecimal("250")), Optional.empty()), ADMIN));

        // Assert
        assertThat(finance.lireParametres().traiter(new LireParametresFinanceRequete(finance.locataire))).get().satisfies(vue -> {
            assertThat(vue.deviseTenue()).isEqualTo("USD");
            assertThat(vue.seuilApprobation()).hasValueSatisfying(seuil -> assertThat(seuil).isEqualByComparingTo("250"));
            assertThat(vue.version()).isEqualTo(2);
        });
    }

    @Test
    void doitRefuserUneDeviseDeTenueMalFormee() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> finance.remplacerParametres().traiter(devise("us", 0)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("deviseTenue", Devise.INVALIDE));
    }

    @Test
    void doitFigerLaDeviseDeTenueDesQueLeTenantAUnBudgetOuUneEcriture() {
        // Arrange
        BancFinance avecBudget = new BancFinance();
        avecBudget.budgets.ajouter(BudgetsFabrique.brouillon(avecBudget.locataire, new SiteId(UUID.randomUUID())));
        BancFinance avecEcriture = new BancFinance();
        avecEcriture.budgets.inscrire(avecEcriture.locataire, List.of(BudgetsFabrique.ecriture(avecEcriture.locataire,
                new SiteId(UUID.randomUUID()), NatureEcriture.ENGAGEMENT, "10")));
        ErreurChamp figee = new ErreurChamp("deviseTenue", ParametresFinance.DEVISE_FIGEE);

        // Act
        List<Throwable> refus = List.of(avecBudget, avecEcriture).stream()
                .map(banc -> catchThrowable(() -> banc.remplacerParametres().traiter(tenue(banc, "USD")))).toList();

        // Assert
        assertThat(refus).hasSize(2).allSatisfy(erreur -> assertThat(erreur).isInstanceOfSatisfying(ValidationEchouee.class,
                validation -> assertThat(validation.erreurs()).containsExactly(figee)));
        assertThat(avecBudget.remplacerParametres().traiter(tenue(avecBudget, "CAD")).version()).isEqualTo(1);
        assertThat(avecEcriture.remplacerParametres().traiter(tenue(avecEcriture, "CAD")).version()).isEqualTo(1);
    }

    /** Devise de tenue demandée sur la version initiale des paramètres de ce tenant. */
    private static RemplacerParametresFinanceCommande tenue(BancFinance banc, String code) {
        return new RemplacerParametresFinanceCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresFinanceCommande.Reglages(Optional.empty(), Optional.of(code)), ADMIN);
    }

    @Test
    void doitTenirUnBudgetDansLaDeviseDeTenueEtRefuserUneAutreDevise() {
        // Arrange
        budgets.tenirEn("USD");
        UUID camp = budgets.sources.site("CAMP");
        UUID prestataire = UUID.randomUUID();
        budgets.sources.affecter(camp, prestataire, "Cuisine du lac");
        SaisirBudgetCommande cad = budget(camp, prestataire, Optional.of("CAD"));

        // Act
        budgets.saisir().traiter(budget(camp, prestataire, Optional.empty()));

        // Assert
        assertThat(budgets.registres.budgets(budgets.locataire, ca.vinaitsolution.vinafoodservice.finance.application.critere
                .CriteresBudgets.pourControleInterne(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()), new Pagination(1, 5)).elements())
                .singleElement().satisfies(vue -> assertThat(vue.devise()).isEqualTo("USD"));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> budgets.saisir().traiter(cad))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("devise", SaisirBudgetGestionnaire.DEVISE_NON_TENUE));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> budgets.saisir().devise(budgets.locataire, Optional.of("x")))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("devise", Devise.INVALIDE));
    }

    private SaisirBudgetCommande budget(UUID site, UUID prestataire, Optional<String> devise) {
        return new SaisirBudgetCommande(budgets.locataire, new SaisirBudgetCommande.Saisie(Optional.of(site), Optional.of(prestataire),
                Optional.of(2026), BudgetsFabrique.saisies("1000"), devise, SaisirBudgetCommande.Periode.AFFECTATION), BudgetsFabrique.AUTEUR);
    }

    @Test
    void doitInscrireLEngagementDUnAchatEtLesEcrituresDirectesDansLaDeviseDeTenue() {
        // Arrange
        budgets.tenirEn("USD");
        UUID camp = budgets.sources.site("CAMP");
        UUID commande = UUID.randomUUID();
        budgets.sources.acheter(commande, new AchatFinanceVue("C-2026-0009", camp, new BigDecimal("264"), Optional.empty()));
        budgets.imputerAchat().traiter(new ImputerAchatCommande(budgets.locataire, commande,
                new ImputerAchatCommande.Fait(SourceEcriture.COMMANDE, commande, Optional.empty())));

        // Act
        budgets.inscrire().traiter(new InscrireEcrituresCommande(budgets.locataire, new InscrireEcrituresCommande.Fait(SourceEcriture.TRANSFERT,
                UUID.randomUUID(), "T-2026-0001", LocalDate.of(2026, 11, 30), "USD"),
                List.of(new InscrireEcrituresCommande.Ligne(camp, NatureEcriture.CHARGE_INTERNE, BigDecimal.TEN))));

        // Assert
        Page<EcritureVue> ecritures = budgets.registres.ecritures(budgets.locataire, BudgetsFabrique.ecrituresDuSiteEntier(BudgetsFabrique.EXERCICE,
                Optional.empty(), Optional.empty(), Optional.empty()), new Pagination(1, 10));
        assertThat(ecritures.elements()).hasSize(2).allSatisfy(ecriture -> {
            assertThat(ecriture.montant().devise()).isEqualTo("USD");
            assertThat(ecriture.conversion()).isEmpty();
        });
    }

    @Test
    void doitRefuserDInscrireDesEcrituresDirectesDansUneAutreDevise() {
        // Arrange
        budgets.tenirEn("USD");
        UUID camp = budgets.sources.site("CAMP");
        InscrireEcrituresCommande enDollarsCanadiens = new InscrireEcrituresCommande(budgets.locataire, new InscrireEcrituresCommande.Fait(
                SourceEcriture.REPONSE, UUID.randomUUID(), "CR-2026-0001", LocalDate.of(2026, 11, 30), "CAD"),
                List.of(new InscrireEcrituresCommande.Ligne(camp, NatureEcriture.AJUSTEMENT, BigDecimal.TEN)));

        // Act
        Throwable refus = catchThrowable(() -> budgets.inscrire().traiter(enDollarsCanadiens));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(DeviseNonTenue.class, exception ->
                assertThat(exception.code()).isEqualTo(DeviseNonTenue.CODE));
        assertThat(budgets.registres.derniereEcriture(budgets.locataire)).isEmpty();
    }
}
