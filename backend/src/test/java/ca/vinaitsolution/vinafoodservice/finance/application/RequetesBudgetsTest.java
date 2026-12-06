package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirPrevisionnelCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ConsulterConsommationRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.PrevisionnelHebdomadaireRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelHebdomadaireVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PrevisionnelTropVaste;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancBudgets;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Consommation des budgets et prévisionnel hebdomadaire sur la doublure (VF-22, EF-51 à EF-53 ; ADR 0159, 0160). */
class RequetesBudgetsTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 11, 30);

    private final BancBudgets banc = new BancBudgets();

    private ConsulterConsommationRequete consommation(Optional<UUID> site, Optional<UUID> prestataire) {
        return new ConsulterConsommationRequete(banc.locataire, Optional.of(2026),
                new ConsulterConsommationRequete.Filtre(site, prestataire, Optional.of("MENSUELLE")));
    }

    private void inscrire(UUID site, LocalDate jour, NatureEcriture nature, String montant) {
        banc.registres.inscrire(banc.locataire, List.of(BudgetsFabrique.ecriture(banc.locataire,
                new Ecriture.Imputation(new SiteId(site), jour), nature, montant)));
    }

    private void saisirPrevisionnel(UUID site, String montant) {
        banc.saisirPrevisionnel().traiter(new SaisirPrevisionnelCommande(banc.locataire, site, "2026-W49",
                Optional.of(new BigDecimal(montant)), new Acteur("gerant")));
    }

    @Test
    void doitRetenirParPrestataireLeSiteSansBudgetNommeParCeluiQuiLeDessert() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID cafeteria = banc.sources.site("CAFE");
        Budget budget = BudgetsFabrique.approuve(banc.locataire, new SiteId(camp));
        banc.registres.ajouter(budget);
        UUID prestataire = UUID.randomUUID();
        banc.sources.affecter(cafeteria, prestataire, "Cuisine du lac");

        // Act
        ConsommationVue vue = banc.consommation().traiter(consommation(Optional.empty(), Optional.of(prestataire)));

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.site().id()).isEqualTo(cafeteria);
            assertThat(site.site().prestataire()).hasValueSatisfying(dessert -> assertThat(dessert.nom()).isEqualTo("Cuisine du lac"));
            assertThat(site.budgetId()).isEmpty();
        });
    }

    @Test
    void doitRetenirParPrestataireLeSiteDontLeBudgetLeNomme() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        Budget budget = BudgetsFabrique.approuve(banc.locataire, new SiteId(camp));
        banc.registres.ajouter(budget);
        banc.sources.affecter(camp, UUID.randomUUID(), "Successeur");

        // Act
        ConsommationVue vue = banc.consommation().traiter(consommation(Optional.empty(),
                Optional.of(budget.affectation().prestataire().id().valeur())));

        // Assert
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.budgetId()).contains(budget.id().valeur());
            assertThat(site.site().prestataire()).hasValueSatisfying(nomme -> assertThat(nomme.nom()).isEqualTo("Cuisine boréale"));
        });
    }

    @Test
    void doitRepartirLeRealiseDansLesPeriodesDeSesJours() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        banc.registres.ajouter(BudgetsFabrique.approuve(banc.locataire, new SiteId(camp)));
        inscrire(camp, LocalDate.of(2026, 3, 2), NatureEcriture.COMPTE_A_PAYER, "300");
        inscrire(camp, LocalDate.of(2026, 7, 31), NatureEcriture.COMPTE_A_PAYER, "700");
        inscrire(camp, LocalDate.of(2026, 7, 1), NatureEcriture.ENGAGEMENT, "50");

        // Act
        ConsommationVue vue = banc.consommation().traiter(consommation(Optional.of(camp), Optional.empty()));

        // Assert
        assertThat(vue.periodes()).hasSize(12);
        assertThat(vue.periodes().get(2).realise()).isEqualByComparingTo("300");
        assertThat(vue.periodes().get(6).realise()).isEqualByComparingTo("700");
        assertThat(vue.periodes().get(6).engage()).isEqualByComparingTo("50");
        assertThat(vue.periodes().get(5).realise()).isEqualByComparingTo("0");
        assertThat(vue.periodes().get(6).budget()).isEqualByComparingTo("10000");
        assertThat(vue.indicateurs().cumuls().realise()).isEqualByComparingTo("1000");
    }

    @Test
    void doitRendreUneConsommationVideSansSiteDansLaPortee() {
        // Act
        ConsommationVue vue = banc.consommation().traiter(consommation(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(vue.sites()).isEmpty();
        assertThat(vue.periodes()).allSatisfy(periode -> assertThat(periode.realise()).isEqualByComparingTo("0"));
        assertThat(vue.indicateurs().aUnBudget()).isFalse();
    }

    @Test
    void doitRefuserLaConsommationDUnSiteInconnu() {
        // Arrange
        ConsulterConsommationRequete requete = consommation(Optional.of(UUID.randomUUID()), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> banc.consommation().traiter(requete)).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitRefuserUnePermissionQuiNeVautNullePart() {
        // Arrange
        banc.restreindre(PermissionBudget.LIRE);
        ConsulterConsommationRequete requete = consommation(Optional.empty(), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> banc.consommation().traiter(requete)).isInstanceOf(BudgetHorsPortee.class);
    }

    @Test
    void doitSommerLesSaisiesEtLeCalculDesSitesDeLaPortee() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID cafeteria = banc.sources.site("CAFE");
        UUID diner = UUID.randomUUID();
        UUID poulet = UUID.randomUUID();
        banc.sources.prevoir(camp, new CalculPrevisionnel.RepasPrevu(LUNDI, diner, 10));
        banc.sources.servir(camp, new CalculPrevisionnel.MenuServi(LUNDI, diner, List.of(poulet)));
        banc.sources.chiffrer(poulet, new CalculPrevisionnel.CoutRecette(Optional.empty(), new BigDecimal("4.00"), false));
        saisirPrevisionnel(camp, "100");
        saisirPrevisionnel(cafeteria, "25");
        inscrire(camp, LUNDI.plusDays(1), NatureEcriture.COMPTE_A_PAYER, "30");

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.empty(), Optional.empty()));

        // Assert
        assertThat(vue.au()).isEqualTo(LocalDate.of(2026, 12, 6));
        assertThat(vue.estModifiable()).isFalse();
        assertThat(vue.semaines().getLast().saisi()).hasValueSatisfying(saisi -> assertThat(saisi).isEqualByComparingTo("125"));
        assertThat(vue.semaines().getLast().montants().previsionnel()).isEqualByComparingTo("125");
        assertThat(vue.semaines().getLast().montants().calcule()).isEqualByComparingTo("40");
        assertThat(vue.semaines().getLast().montants().realise()).isEqualByComparingTo("30");
        assertThat(vue.semaines().getFirst().saisi()).isEmpty();
        assertThat(vue.semaines().getFirst().montants().previsionnel()).isEqualByComparingTo("40");
    }

    @Test
    void doitRendreSixSemainesVidesSansSiteDansLaPortee() {
        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W10"), Optional.empty()));

        // Assert
        assertThat(vue.semaines()).hasSize(6).allSatisfy(semaine -> {
            assertThat(semaine.montants().previsionnel()).isEqualByComparingTo("0");
            assertThat(semaine.montants().realise()).isEqualByComparingTo("0");
        });
    }

    @Test
    void doitDireModifiableLePrevisionnelDUnSiteDeLaPorteeDeSaisie() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        banc.restreindre(PermissionBudget.PREVISIONNEL, camp);

        // Act
        PrevisionnelHebdomadaireVue vue = banc.previsionnel().traiter(new PrevisionnelHebdomadaireRequete(banc.locataire,
                Optional.of("2026-W49"), Optional.of(camp)));

        // Assert
        assertThat(vue.estModifiable()).isTrue();
        assertThat(vue.siteId()).contains(camp);
    }

    @Test
    void doitRefuserLePrevisionnelDUnSiteHorsDeLaPortee() {
        // Arrange
        UUID camp = banc.sources.site("CAMP");
        UUID cafeteria = banc.sources.site("CAFE");
        banc.restreindre(PermissionBudget.LIRE, camp);
        PrevisionnelHebdomadaireRequete requete = new PrevisionnelHebdomadaireRequete(banc.locataire, Optional.empty(), Optional.of(cafeteria));

        // Act & Assert
        assertThatThrownBy(() -> banc.previsionnel().traiter(requete)).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitRefuserLePrevisionnelDePlusDeVingtSites() {
        // Arrange
        IntStream.rangeClosed(1, 21).forEach(rang -> banc.sources.site("S" + rang));
        PrevisionnelHebdomadaireRequete requete = new PrevisionnelHebdomadaireRequete(banc.locataire, Optional.empty(), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> banc.previsionnel().traiter(requete)).isInstanceOf(PrevisionnelTropVaste.class);
    }
}
