package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.TableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.TableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCouts;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceDenreesASurveiller;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceValeurInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.TableauDeBordValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CommandesSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EtatInventairePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.IndicateurTableauVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.TableauDeBordPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancTableauDeBord;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ProductionPilotageContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.BudgetIndisponible;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancTableauDeBord.montant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Tableaux de bord par profil (VF-25, VF-52 ; EF-60) : composition du profil de la personne, budget annoncé, profils offerts, composition, portée, périodes, indisponibilité annoncée. */
class TableauxDeBordPilotageTest {

    private static final LocalDate AUJOURDHUI = BancPilotage.AUJOURDHUI;
    private static final LocalDate NOVEMBRE = LocalDate.of(2026, 11, 12);

    private final BancTableauDeBord banc = new BancTableauDeBord();
    private final UUID poulet = UUID.randomUUID();
    private final UUID pouding = UUID.randomUUID();

    @Test
    void doitComposerLeTerrainDuPremierSiteDansLOrdreDuTenant() {
        // Arrange
        banc.toutLeTenant();
        banc.composition.clear();
        banc.composition.addAll(List.of("PRESENCES_PREVUES", "COUTS_SERVIS"));
        banc.presences.add(new DecompteSitePilotageVue(banc.rapports.camp, 20));
        banc.presences.add(new DecompteSitePilotageVue(banc.rapports.cafeteria, 7));
        banc.rapports.servir(banc.rapports.camp, AUJOURDHUI, poulet, "10");
        banc.rapports.couts.fixer(banc.rapports.camp, new BancPilotage.Couts.Jours(AUJOURDHUI, AUJOURDHUI), poulet, "2.00");

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.empty(), Optional.empty());

        // Assert
        assertThat(tableau.profil()).contains(ProfilTableau.TERRAIN);
        assertThat(tableau.profils()).containsExactly(ProfilTableau.values());
        assertThat(tableau.cadrage().site()).contains(banc.rapports.camp);
        assertThat(tableau.cadrage().periode()).isEqualTo(new Periode(AUJOURDHUI, AUJOURDHUI));
        assertThat(tableau.indicateurs()).extracting(IndicateurTableauVue::indicateur)
                .containsExactly(IndicateurPilotage.PRESENCES_PREVUES, IndicateurPilotage.COUTS_SERVIS);
        assertThat(valeur(tableau, IndicateurPilotage.PRESENCES_PREVUES)).isEqualByComparingTo("20");
        MesureIndicateur couts = mesure(tableau, IndicateurPilotage.COUTS_SERVIS);
        assertThat(couts.valeurs().valeur()).contains(montant("2.00"));
        assertThat(couts.facteurs()).containsExactly(new MesureIndicateur.Facteur(SourceCouts.MONTANT, montant("20.00")),
                new MesureIndicateur.Facteur(SourceCouts.PORTIONS, BigDecimal.TEN),
                new MesureIndicateur.Facteur(SourceCouts.METS_NON_CHIFFRES, BigDecimal.ZERO));
    }

    @Test
    void doitConsoliderLesSitesDeLaPorteeDuGestionnaire() {
        // Arrange
        banc.toutLeTenant();
        banc.commandes.add(new CommandesSitePilotageVue(banc.rapports.camp, 2, 0));
        banc.commandes.add(new CommandesSitePilotageVue(banc.rapports.cafeteria, 1, 3));
        banc.cycles.add(new DecompteSitePilotageVue(banc.rapports.cafeteria, 1));

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("GESTIONNAIRE"), Optional.empty());

        // Assert
        assertThat(tableau.cadrage().site()).isEmpty();
        assertThat(tableau.cadrage().periode()).isEqualTo(new Periode(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6)));
        assertThat(valeur(tableau, IndicateurPilotage.COMMANDES_A_VALIDER)).isEqualByComparingTo("3");
        assertThat(mesure(tableau, IndicateurPilotage.COMMANDES_ENVOYEES).parSite()).containsOnlyKeys(banc.rapports.cafeteria);
        assertThat(valeur(tableau, IndicateurPilotage.CYCLES_EN_VALIDATION)).isEqualByComparingTo("1");
        assertThat(indicateur(tableau, IndicateurPilotage.VALEUR_INVENTAIRE).bornes().nombreSites()).isEqualTo(2);
    }

    @Test
    void doitRestreindreLeChefAuTerrainDeSesSitesEtASesLectures() {
        // Arrange
        banc.limiter("prevision.lire", banc.rapports.cafeteria);

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.empty(), Optional.empty());

        // Assert
        assertThat(tableau.profils()).containsExactly(ProfilTableau.TERRAIN);
        assertThat(tableau.sites()).extracting(SitePilotageVue::id).containsExactly(banc.rapports.cafeteria);
        assertThat(tableau.cadrage().site()).contains(banc.rapports.cafeteria);
        assertThat(tableau.indicateurs()).extracting(IndicateurTableauVue::indicateur).containsExactly(IndicateurPilotage.PRESENCES_PREVUES);
    }

    @Test
    void doitTaireUnIndicateurQuiNeLitPasLeSiteChoisi() {
        // Arrange
        banc.limiter("prevision.lire", banc.rapports.cafeteria);
        banc.limiter("menu.lire", banc.rapports.camp);

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("TERRAIN"), Optional.of(banc.rapports.camp));

        // Assert
        assertThat(tableau.sites()).hasSize(2);
        assertThat(tableau.indicateurs()).extracting(IndicateurTableauVue::indicateur).containsExactly(IndicateurPilotage.CYCLES_EN_VALIDATION);
    }

    @Test
    void doitNeConsoliderLOrganisationQuAvecLesLecturesDuTenantEntier() {
        // Arrange
        banc.toutLeTenant();
        banc.limiter("inventaire.lire", banc.rapports.camp);
        banc.inventaires.add(new EtatInventairePilotageVue(banc.rapports.camp, montant("1500.00"), 40,
                new EtatInventairePilotageVue.Surveillance(1, 2)));

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("ORGANISATION"), Optional.empty());

        // Assert
        assertThat(tableau.indicateurs()).extracting(IndicateurTableauVue::indicateur)
                .doesNotContain(IndicateurPilotage.VALEUR_INVENTAIRE, IndicateurPilotage.DENREES_A_SURVEILLER)
                .contains(IndicateurPilotage.COUTS_SERVIS, IndicateurPilotage.PERTES);
        assertThat(valeur(lire(Optional.of("DIRECTION"), Optional.empty()), IndicateurPilotage.DENREES_A_SURVEILLER))
                .isEqualByComparingTo("3");
    }

    @Test
    void doitComparerLesPertesDeLaDirectionAuMoisPrecedent() {
        // Arrange
        banc.toutLeTenant();
        perdre(AUJOURDHUI, "12.00");
        perdre(NOVEMBRE, "8.00");

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("DIRECTION"), Optional.empty());

        // Assert
        IndicateurTableauVue pertes = indicateur(tableau, IndicateurPilotage.PERTES);
        assertThat(pertes.bornes().periode()).isEqualTo(new Periode(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
        assertThat(pertes.bornes().periodeComparee()).contains(new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
        assertThat(pertes.mesure()).get().satisfies(mesure -> {
            assertThat(mesure.valeurs().valeur()).contains(montant("12.00"));
            assertThat(mesure.valeurs().comparee()).contains(montant("8.00"));
            assertThat(mesure.facteurs()).containsExactly(new MesureIndicateur.Facteur(SourceCouts.PERTES_NON_VALORISEES, BigDecimal.ZERO));
        });
        assertThat(indicateur(tableau, IndicateurPilotage.PRESENCES_PREVUES).bornes().periodeComparee()).isEmpty();
        assertThat(indicateur(tableau, IndicateurPilotage.COUTS_SERVIS).mesure()).get()
                .satisfies(mesure -> assertThat(mesure.valeurs().valeur()).isEmpty());
    }

    @Test
    void doitNeMesurerQueLesPertesDesJoursDuPrestataireDeLaPersonne() {
        // Arrange
        banc.toutLeTenant();
        LocalDate releve = LocalDate.of(2026, 12, 3);
        banc.rapports.affectations.clear();
        banc.rapports.affectations.add(new AffectationPilotageVue(banc.rapports.camp, banc.rapports.prestataire, "Services Boréal",
                LocalDate.of(2020, 1, 1), Optional.of(releve)));
        banc.rapports.affectations.add(new AffectationPilotageVue(banc.rapports.camp, UUID.randomUUID(), "Nordique", releve,
                Optional.empty()));
        banc.rapports.part = new PartBudget.DuPrestataire(banc.rapports.prestataire);
        perdre(releve.minusDays(1), "5.00");
        perdre(AUJOURDHUI, "12.00");
        perdre(NOVEMBRE, "8.00");

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("DIRECTION"), Optional.empty());

        // Assert
        assertThat(indicateur(tableau, IndicateurPilotage.PERTES).mesure()).get().satisfies(mesure -> {
            assertThat(mesure.valeurs().valeur()).contains(montant("5.00"));
            assertThat(mesure.valeurs().comparee()).contains(montant("8.00"));
        });
    }

    @Test
    void doitAnnoncerUnIndicateurIndisponibleSansEteindreLesAutres() {
        // Arrange
        banc.toutLeTenant();
        banc.remplacees.put(IndicateurPilotage.VALEUR_INVENTAIRE, demande -> {
            throw new IllegalStateException("base indisponible");
        });
        banc.remplacees.put(IndicateurPilotage.COUTS_SERVIS, demande -> {
            throw new RapportTropVaste();
        });

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("GESTIONNAIRE"), Optional.empty());

        // Assert
        assertThat(indicateur(tableau, IndicateurPilotage.VALEUR_INVENTAIRE).motif()).contains(TableauDeBordGestionnaire.INDISPONIBLE);
        assertThat(indicateur(tableau, IndicateurPilotage.VALEUR_INVENTAIRE).etat()).isEqualTo(EtatIndicateur.INDISPONIBLE);
        assertThat(indicateur(tableau, IndicateurPilotage.COUTS_SERVIS).motif()).contains(RapportTropVaste.CODE);
        assertThat(indicateur(tableau, IndicateurPilotage.PERTES).etat()).isEqualTo(EtatIndicateur.DISPONIBLE);
    }

    @Test
    void doitRendreUnTableauVideSansAucuneLecture() {
        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("DIRECTION"), Optional.empty());

        // Assert
        assertThat(tableau).isEqualTo(TableauDeBordPilotageVue.vide(AUJOURDHUI, Optional.empty()));
    }

    @Test
    void doitRefuserUnProfilInconnu() {
        // Arrange
        banc.toutLeTenant();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lire(Optional.of("CUISINE"), Optional.empty()))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("profil",
                        TableauDeBordValidation.PROFIL_INVALIDE)));
    }

    @Test
    void doitRefuserUnProfilNonOffert() {
        // Arrange
        banc.limiter("menu.lire", banc.rapports.camp);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lire(Optional.of("DIRECTION"), Optional.empty()))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("profil",
                        TableauDeBordValidation.PROFIL_NON_OFFERT)));
    }

    @Test
    void doitRefuserUnSitePourLaVueConsolidee() {
        // Arrange
        banc.toutLeTenant();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> lire(Optional.of("ORGANISATION"), Optional.of(banc.rapports.camp)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("siteId",
                        TableauDeBordValidation.SITE_HORS_PROFIL)));
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsDeLaPortee() {
        // Arrange
        banc.limiter("menu.lire", banc.rapports.camp);

        // Act & Assert
        assertThatExceptionOfType(SitePilotageIntrouvable.class)
                .isThrownBy(() -> lire(Optional.of("TERRAIN"), Optional.of(banc.rapports.cafeteria)));
    }

    @Test
    void doitRestreindreLaDirectionAuSiteDemande() {
        // Arrange
        banc.toutLeTenant();
        banc.cycles.add(new DecompteSitePilotageVue(banc.rapports.camp, 2));
        banc.cycles.add(new DecompteSitePilotageVue(banc.rapports.cafeteria, 1));

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("DIRECTION"), Optional.of(banc.rapports.cafeteria));

        // Assert
        assertThat(tableau.cadrage().site()).contains(banc.rapports.cafeteria);
        assertThat(valeur(tableau, IndicateurPilotage.CYCLES_EN_VALIDATION)).isEqualByComparingTo("1");
    }

    @Test
    void doitPublierLaValeurDuStockEtSesDenrees() {
        // Arrange
        banc.toutLeTenant();
        banc.inventaires.add(new EtatInventairePilotageVue(banc.rapports.camp, montant("1500.00"), 40,
                new EtatInventairePilotageVue.Surveillance(1, 2)));
        banc.inventaires.add(new EtatInventairePilotageVue(banc.rapports.cafeteria, montant("250.50"), 12,
                new EtatInventairePilotageVue.Surveillance(0, 0)));

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("GESTIONNAIRE"), Optional.empty());

        // Assert
        assertThat(mesure(tableau, IndicateurPilotage.VALEUR_INVENTAIRE)).satisfies(mesure -> {
            assertThat(mesure.valeurs().valeur()).contains(montant("1750.50"));
            assertThat(mesure.facteurs()).containsExactly(new MesureIndicateur.Facteur(SourceValeurInventaire.DENREES_EN_STOCK,
                    BigDecimal.valueOf(52)));
        });
        assertThat(mesure(tableau, IndicateurPilotage.DENREES_A_SURVEILLER).facteurs()).containsExactly(
                new MesureIndicateur.Facteur(SourceDenreesASurveiller.STOCKS_NEGATIFS, BigDecimal.ONE),
                new MesureIndicateur.Facteur(SourceDenreesASurveiller.ECARTS_HORS_SEUIL, BigDecimal.TWO));
    }

    @Test
    void doitIgnorerUnIndicateurRetireDuLogiciel() {
        // Arrange
        banc.toutLeTenant();
        banc.composition.clear();
        banc.composition.addAll(List.of("STOCKS_RETIRES", "CYCLES_EN_VALIDATION"));

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("TERRAIN"), Optional.empty());

        // Assert
        assertThat(tableau.indicateurs()).extracting(IndicateurTableauVue::indicateur).containsExactly(IndicateurPilotage.CYCLES_EN_VALIDATION);
    }

    @Test
    void doitComposerLeTableauDuProfilDeLaPersonneEtLeNommer() {
        // Arrange
        banc.toutLeTenant();
        banc.composition.clear();
        banc.composition.addAll(List.of("BUDGET", "CYCLES_EN_VALIDATION"));
        banc.profilComposition = Optional.of("Direction");
        banc.budgets.add(new BudgetSitePilotageVue(banc.rapports.camp, UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(
                montant("1200.00"), montant("1000.00"), montant("900.00"), montant("0.00"), montant("300.00")), Optional.empty(),
                Optional.empty()));

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("GESTIONNAIRE"), Optional.empty());

        // Assert
        assertThat(tableau.composition()).contains("Direction");
        assertThat(tableau.indicateurs()).extracting(IndicateurTableauVue::indicateur)
                .containsExactly(IndicateurPilotage.BUDGET, IndicateurPilotage.CYCLES_EN_VALIDATION);
        assertThat(valeur(tableau, IndicateurPilotage.BUDGET)).isEqualByComparingTo("90.0");
        assertThat(indicateur(tableau, IndicateurPilotage.BUDGET).bornes().periode()).isEqualTo(new Periode(AUJOURDHUI, AUJOURDHUI));
        assertThat(mesure(tableau, IndicateurPilotage.BUDGET).devise()).contains("CAD");
    }

    @Test
    void doitAnnoncerLeBudgetNonPermisSansLeMontrerNiOffrirDeProfilPourLui() {
        // Arrange
        banc.composition.clear();
        banc.composition.addAll(List.of("BUDGET", "CYCLES_EN_VALIDATION"));
        banc.limiter("menu.lire", banc.rapports.camp);

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.empty(), Optional.empty());

        // Assert
        assertThat(tableau.profils()).containsExactly(ProfilTableau.TERRAIN);
        IndicateurTableauVue budget = indicateur(tableau, IndicateurPilotage.BUDGET);
        assertThat(budget.etat()).isEqualTo(EtatIndicateur.INDISPONIBLE);
        assertThat(budget.motif()).contains(TableauDeBordGestionnaire.NON_PERMIS);
        assertThat(budget.mesure()).isEmpty();
        assertThat(budget.bornes().nombreSites()).isZero();
        assertThat(tableau.sites()).extracting(SitePilotageVue::id).containsExactly(banc.rapports.camp);
    }

    @Test
    void doitRendreVideSansAutreLectureQueLeBudgetAnnonce() {
        // Arrange
        banc.composition.clear();
        banc.composition.add("BUDGET");
        banc.profilComposition = Optional.of("Résidents");

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.empty(), Optional.empty());

        // Assert
        assertThat(tableau).isEqualTo(TableauDeBordPilotageVue.vide(AUJOURDHUI, Optional.of("Résidents")));
    }

    @Test
    void doitAnnoncerLeBudgetSansBudgetApprouve() {
        // Arrange
        banc.toutLeTenant();
        banc.composition.clear();
        banc.composition.add("BUDGET");

        // Act
        TableauDeBordPilotageVue tableau = lire(Optional.of("ORGANISATION"), Optional.empty());

        // Assert
        assertThat(indicateur(tableau, IndicateurPilotage.BUDGET).motif()).contains(BudgetIndisponible.CODE);
        assertThat(indicateur(tableau, IndicateurPilotage.BUDGET).bornes().nombreSites()).isEqualTo(2);
    }

    private TableauDeBordPilotageVue lire(Optional<String> profil, Optional<UUID> site) {
        return banc.gestionnaire().traiter(new TableauDeBordRequete(banc.rapports.locataire, BancTableauDeBord.PERSONNE, profil, site));
    }

    private void perdre(LocalDate jour, String valeur) {
        banc.rapports.production.perdre(banc.rapports.locataire, new ProductionPilotageContrat.Perdu(banc.rapports.camp, jour,
                Optional.empty(), pouding, new ProductionPilotageContrat.Perdu.Detail(true, "Pouding", BigDecimal.ONE,
                Optional.of(new BigDecimal(valeur)), false), ProductionPilotageContrat.Perdu.COMMUN));
    }

    private static IndicateurTableauVue indicateur(TableauDeBordPilotageVue tableau, IndicateurPilotage code) {
        return tableau.indicateurs().stream().filter(indicateur -> indicateur.indicateur() == code).findFirst().orElseThrow();
    }

    private static MesureIndicateur mesure(TableauDeBordPilotageVue tableau, IndicateurPilotage code) {
        return indicateur(tableau, code).mesure().orElseThrow();
    }

    private static BigDecimal valeur(TableauDeBordPilotageVue tableau, IndicateurPilotage code) {
        return mesure(tableau, code).valeurs().valeur().orElseThrow();
    }
}
