package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.EvolutionCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ParametresRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RapportCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ReferencesPilotageRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CleLigne;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ReferencesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Attribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PertesValorisees;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ProductionPilotageContrat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Rapports de coûts (VF-24 ; EF-13 à EF-16) : portée, validation, consolidation, comparaison, attribution, évolution, export. */
class RapportsPilotageTest {

    private static final LocalDate OCTOBRE = LocalDate.of(2026, 10, 10);
    private static final LocalDate NOVEMBRE = LocalDate.of(2026, 11, 10);
    private static final LocalDate FIN_OCTOBRE = LocalDate.of(2026, 10, 31);
    private static final LocalDate FIN_NOVEMBRE = LocalDate.of(2026, 11, 30);

    private final BancPilotage banc = new BancPilotage();
    private final UUID poulet = UUID.randomUUID();
    private final UUID pouding = UUID.randomUUID();

    @Test
    void doitOuvrirLOrganisationEtTousLesSitesAuTenantEntier() {
        // Act
        ReferencesPilotageVue references = banc.references().traiter(new ReferencesPilotageRequete(banc.locataire));

        // Assert
        assertThat(references.organisationEntiere()).isTrue();
        assertThat(references.sites()).hasSize(2);
        assertThat(references.axes()).contains(AxeConsolidation.ORGANISATION);
    }

    @Test
    void doitLimiterLesSitesAuxLecturesDesRapportsEtDesCouts() {
        // Arrange
        // rapports sur les deux sites, coûts sur le camp seulement
        banc.sitesPilotage = Optional.of(Set.of(banc.camp, banc.cafeteria));
        banc.sitesCout = Optional.of(Set.of(banc.camp));

        // Act
        ReferencesPilotageVue references = banc.references().traiter(new ReferencesPilotageRequete(banc.locataire));

        // Assert
        assertThat(references.organisationEntiere()).isFalse();
        assertThat(references.sites()).extracting(site -> site.id()).containsExactly(banc.camp);
        assertThat(references.axes()).doesNotContain(AxeConsolidation.ORGANISATION).hasSize(8);
    }

    @Test
    void doitExigerLesLecturesSurToutLeTenantPourLOrganisation() {
        // Arrange
        banc.sitesCout = Optional.of(Set.of(banc.camp));

        // Act & Assert
        assertThatThrownBy(() -> banc.rapport().traiter(requete("SERVI", "ORGANISATION", Optional.empty())))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("axe", "pilotage.rapport.axe-hors-portee")));
    }

    @Test
    void doitRefuserUnSiteHorsDeLaPortee() {
        // Arrange
        banc.sitesPilotage = Optional.of(Set.of(banc.camp));

        // Act & Assert
        assertThatThrownBy(() -> banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, parametres("SERVI", "SITE",
                Optional.of(NOVEMBRE), Optional.of(banc.cafeteria)), new Pagination(1, 20), "fr-CA")))
                .isInstanceOf(SitePilotageIntrouvable.class);
    }

    @Test
    void doitRestreindreLeRapportAuSiteDemande() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "1");
        banc.servir(banc.cafeteria, OCTOBRE, poulet, "1");

        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, parametres("SERVI", "SITE",
                Optional.empty(), Optional.of(banc.camp)), new Pagination(1, 20), "fr-CA"));

        // Assert
        assertThat(rapport.lignes().elements()).extracting(ligne -> ligne.libelle().orElseThrow()).containsExactly("Camp Lac-Vert");
    }

    @Test
    void doitComparerDeuxExportsSurLeNomLeTypeEtLeContenu() {
        // Arrange
        ExportVue reference = new ExportVue("a.csv", "text/csv", new byte[] {1});

        // Act
        boolean egalASoiMeme = reference.equals(reference);

        // Assert
        assertThat(egalASoiMeme).isTrue();
        assertThat(reference)
                .isNotEqualTo(new ExportVue("b.csv", "text/csv", new byte[] {1}))
                .isNotEqualTo(new ExportVue("a.csv", "application/pdf", new byte[] {1}))
                .isNotEqualTo(new ExportVue("a.csv", "text/csv", new byte[] {2}));
    }

    @Test
    void doitRapporterToutesLesErreursDeParametresEnsemble() {
        // Arrange
        ParametresRapportRequete invalides = new ParametresRapportRequete(Optional.of("INCONNU"), Optional.empty(),
                new ParametresRapportRequete.Periodes(Optional.empty(), Optional.empty()), Optional.of("INCONNU"), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, invalides, new Pagination(1, 20), "fr-CA")))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ)
                        .containsExactlyInAnyOrder("rapport", "periodicite", "axe", "periodeA"));
    }

    @Test
    void doitComparerLesSitesEtAttribuerLaVariation() {
        // Arrange
        // 100 portions de poulet au camp en octobre à 2 $ ; 120 en novembre, nouvelle version à 2,50 $ puis 3 $ aux prix
        // de novembre ; la cafétéria sert 10 poudings en novembre seulement à 1 $
        banc.servir(banc.camp, OCTOBRE, poulet, "100");
        banc.servir(banc.camp, NOVEMBRE, poulet, "120");
        banc.servir(banc.cafeteria, NOVEMBRE, pouding, "10");
        banc.couts.fixer(banc.camp, new BancPilotage.Couts.Jours(FIN_OCTOBRE, FIN_OCTOBRE), poulet, "2.00");
        banc.couts.fixer(banc.camp, new BancPilotage.Couts.Jours(FIN_NOVEMBRE, FIN_OCTOBRE), poulet, "2.50");
        banc.couts.fixer(banc.camp, new BancPilotage.Couts.Jours(FIN_NOVEMBRE, FIN_NOVEMBRE), poulet, "3.00");
        banc.couts.fixer(banc.cafeteria, new BancPilotage.Couts.Jours(FIN_NOVEMBRE, FIN_NOVEMBRE), pouding, "1.00");

        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(requete("SERVI", "SITE", Optional.of(NOVEMBRE)));

        // Assert
        assertThat(rapport.cadre().periodes().a()).isEqualTo(new Periode(LocalDate.of(2026, 10, 1), FIN_OCTOBRE));
        assertThat(rapport.lignes().elements()).extracting(ligne -> ligne.libelle().orElseThrow())
                .containsExactly("Cafétéria Centre-Nord", "Camp Lac-Vert");
        LigneRapportVue camp = rapport.lignes().elements().get(1);
        assertThat(camp.valeurs().a().montant()).isEqualByComparingTo("200.00");
        assertThat(camp.valeurs().b().orElseThrow().montant()).isEqualByComparingTo("360.00");
        assertThat(camp.valeurs().attribution()).contains(new Attribution(new BigDecimal("60.00"), new BigDecimal("60.00"),
                new BigDecimal("40.00")));
        assertThat(rapport.total().valeurs().b().orElseThrow().montant()).isEqualByComparingTo("370.00");
        assertThat(rapport.total().valeurs().b().orElseThrow().coutUnitaire()).contains(new BigDecimal("2.85"));
        assertThat(camp.ecartMoyenne()).contains(new BigDecimal("0.15"));
        assertThat(rapport.total().cle()).isEmpty();
        assertThat(rapport.explication().referenceA()).isEqualTo(FIN_OCTOBRE);
        assertThat(rapport.explication().referenceB()).contains(FIN_NOVEMBRE);
        assertThat(rapport.explication().lacunes().metsNonChiffres()).isZero();
        assertThat(banc.couts.demandes).extracting(CoutsPilotage.Demande::recettes).containsExactly(
                Map.of(banc.camp, Set.of(poulet), banc.cafeteria, Set.of(pouding)),
                Map.of(banc.camp, Set.of(poulet), banc.cafeteria, Set.of(pouding)),
                Map.of(banc.camp, Set.of(poulet), banc.cafeteria, Set.of(pouding)));
    }

    @Test
    void doitPaginerLesLignesEtGarderLeTotalEntier() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "1");
        banc.servir(banc.cafeteria, OCTOBRE, poulet, "1");

        // Act
        RapportCoutsVue page = banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, parametres("SERVI", "SITE",
                Optional.empty(), Optional.empty()), new Pagination(2, 1), "fr-CA"));

        // Assert
        assertThat(page.lignes().elements()).hasSize(1);
        assertThat(page.lignes().total()).isEqualTo(2);
        assertThat(page.total().valeurs().a().quantite()).isEqualByComparingTo("2");
        assertThat(page.total().valeurs().b()).isEmpty();
        assertThat(banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, parametres("SERVI", "SITE", Optional.empty(),
                Optional.empty()), new Pagination(5, 1), "fr-CA")).lignes().elements()).isEmpty();
    }

    @Test
    void doitSignalerLesMetsServisSansCout() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "10");

        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(requete("SERVI", "RECETTE", Optional.empty()));

        // Assert
        assertThat(rapport.explication().lacunes().metsNonChiffres()).isEqualTo(1);
        assertThat(rapport.total().valeurs().a().estPartiel()).isTrue();
        assertThat(rapport.total().valeurs().a().montant()).isEqualByComparingTo("0");
        assertThat(rapport.lignes().elements().getFirst().cle()).contains(poulet);
    }

    @Test
    void doitEcarterDuServiLesRepasDontLaProductionEstExclueDesCalculsEtLeDire() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.servir(banc.camp, OCTOBRE.plusDays(1), poulet, "30");
        banc.servir(banc.camp, NOVEMBRE, poulet, "20");
        banc.exclusions.exclure(banc.locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, banc.camp, OCTOBRE.plusDays(1),
                banc.diner));
        banc.exclusions.exclure(banc.locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, banc.camp, NOVEMBRE, banc.diner));

        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(requete("SERVI", "RECETTE", Optional.of(NOVEMBRE)));

        // Assert
        assertThat(rapport.explication().lacunes().repasExclus()).isEqualTo(1);
        assertThat(rapport.total().valeurs().a().quantite()).isEqualByComparingTo("10");
        assertThat(rapport.total().valeurs().b().orElseThrow().quantite()).isEqualByComparingTo("20");
    }

    @Test
    void doitNeConsulterAucuneExclusionPourLesPertes() {
        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(requete("PERTES", "SITE", Optional.empty()));

        // Assert
        assertThat(rapport.explication().lacunes().repasExclus()).isZero();
        assertThat(banc.exclusions.demandes).isEmpty();
    }

    @Test
    void doitNePasChiffrerBQuandRienNYEstServi() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "10");

        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(requete("SERVI", "RECETTE", Optional.of(NOVEMBRE)));

        // Assert
        assertThat(banc.couts.demandes).hasSize(1);
        assertThat(rapport.lignes().elements().getFirst().valeurs().b().orElseThrow().quantite()).isEqualByComparingTo("0");
    }

    @Test
    void doitConsoliderParMenuParPrestataireEtParOrganisation() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.servir(banc.cafeteria, OCTOBRE, pouding, "5");
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(banc.camp, OCTOBRE, Optional.empty(), pouding,
                new ProductionPilotageContrat.Perdu.Detail(true, "Pouding", BigDecimal.ONE, Optional.of(BigDecimal.ONE), false), ProductionPilotageContrat.Perdu.COMMUN));

        // Act
        List<RapportCoutsVue> rapports = List.of(banc.rapport().traiter(requete("SERVI", "MENU", Optional.empty())),
                banc.rapport().traiter(requete("SERVI", "PRESTATAIRE", Optional.empty())),
                banc.rapport().traiter(requete("SERVI", "ORGANISATION", Optional.empty())),
                banc.rapport().traiter(requete("PERTES", "MENU", Optional.empty())));

        // Assert
        assertThat(rapports.get(0).lignes().elements()).extracting(ligne -> ligne.libelle().orElseThrow()).containsExactly("Dîner fr-CA");
        assertThat(rapports.get(1).lignes().elements()).extracting(LigneRapportVue::libelle)
                .containsExactly(Optional.of("Services Boréal"), Optional.empty());
        assertThat(rapports.get(2).lignes().elements()).singleElement().satisfies(ligne -> assertThat(ligne.cle()).isEmpty());
        assertThat(rapports.get(3).lignes().elements()).singleElement().satisfies(ligne -> assertThat(ligne.libelle()).isEmpty());
    }

    @Test
    void doitComparerLaValeurDesPertesSansAttribution() {
        // Arrange
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(banc.camp, OCTOBRE, Optional.of(banc.diner), pouding,
                new ProductionPilotageContrat.Perdu.Detail(true, "Pouding", new BigDecimal("4"), Optional.of(new BigDecimal("8")), false), ProductionPilotageContrat.Perdu.COMMUN));
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(banc.camp, NOVEMBRE, Optional.empty(), poulet,
                new ProductionPilotageContrat.Perdu.Detail(false, "Poulet cru", new BigDecimal("2"), Optional.empty(), false), ProductionPilotageContrat.Perdu.COMMUN));

        // Act
        RapportCoutsVue rapport = banc.rapport().traiter(requete("PERTES", "RECETTE", Optional.of(NOVEMBRE)));

        // Assert
        assertThat(rapport.lignes().elements()).extracting(ligne -> ligne.libelle().orElseThrow()).containsExactly("Pouding", "Poulet cru");
        assertThat(rapport.total().valeurs().attribution()).isEmpty();
        assertThat(rapport.total().valeurs().ecart().orElseThrow().montant()).isEqualByComparingTo("-8.00");
        assertThat(rapport.total().valeurs().b().orElseThrow().estPartiel()).isTrue();
        assertThat(rapport.explication().lacunes().pertesNonValorisees()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnRapportQuiDepasseLaBorneDesFaits() {
        // Arrange
        ProductionPilotage debordee = new ProductionPilotage() {
            @Override
            public List<MetsServiVue> servis(ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId locataire,
                                             CriteresFenetre fenetre) {
                return Collections.nCopies(ProductionPilotage.FAITS_MAX + 1, new MetsServiVue(UUID.randomUUID(), UUID.randomUUID(),
                        UUID.randomUUID(), "Mets", BigDecimal.ONE));
            }

            @Override
            public List<PerteObjetVue> pertes(ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId locataire,
                                              CriteresFenetre fenetre) {
                return Collections.nCopies(ProductionPilotage.FAITS_MAX + 1, new PerteObjetVue(UUID.randomUUID(), Optional.empty(),
                        UUID.randomUUID(), "Perte", new PertesValorisees(Optional.empty(), BigDecimal.ZERO, false, 1),
                        new PerteObjetVue.Classement(UUID.randomUUID(), UUID.randomUUID())));
            }
        };
        CalculRapport calcul = new CalculRapport(debordee, banc.couts, new DonneesExcluesMemoire(), Map.of(), banc.decoupage());
        var parametres = ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresRapportValidation
                .rapport(parametres("SERVI", "SITE", Optional.empty(), Optional.empty()));
        var pertes = ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresRapportValidation
                .rapport(parametres("PERTES", "SITE", Optional.empty(), Optional.empty()));

        // Act
        Throwable servis = catchThrowable(() -> calcul.faits(banc.locataire, parametres, Set.of(banc.camp), BancPilotage.AUJOURDHUI));

        // Assert
        assertThat(servis).isInstanceOf(RapportTropVaste.class);
        assertThatThrownBy(() -> calcul.faits(banc.locataire, pertes, Set.of(banc.camp), BancPilotage.AUJOURDHUI))
                .isInstanceOf(RapportTropVaste.class);
    }

    @Test
    void doitRendreLEvolutionDesDernieresPeriodesDuPlusAncienAuPlusRecent() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.couts.fixer(banc.camp, new BancPilotage.Couts.Jours(FIN_OCTOBRE, FIN_OCTOBRE), poulet, "2.00");

        // Act
        EvolutionVue evolution = banc.evolution().traiter(new EvolutionCoutsRequete(banc.locataire, new EvolutionCoutsRequete.Serie(
                Optional.of("SERVI"), Optional.of("MENSUELLE")), Optional.empty(), OptionalInt.of(3), Optional.empty()));

        // Assert
        assertThat(evolution.points()).extracting(point -> point.periode().debut())
                .containsExactly(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1));
        assertThat(evolution.points().getFirst().valeurs().montant()).isEqualByComparingTo("20.00");
        assertThat(evolution.points().get(1).valeurs().montant()).isEqualByComparingTo("0");
    }

    @Test
    void doitValiderLaSerieDUneEvolution() {
        // Arrange
        EvolutionCoutsRequete tropLongue = new EvolutionCoutsRequete(banc.locataire, new EvolutionCoutsRequete.Serie(Optional.of("X"),
                Optional.of("MENSUELLE")), Optional.of(OCTOBRE), OptionalInt.of(13), Optional.empty());
        EvolutionCoutsRequete tropCourte = new EvolutionCoutsRequete(banc.locataire, new EvolutionCoutsRequete.Serie(Optional.of("PERTES"),
                Optional.of("ANNUELLE")), Optional.of(OCTOBRE), OptionalInt.of(1), Optional.empty());
        EvolutionCoutsRequete parDefaut = new EvolutionCoutsRequete(banc.locataire, new EvolutionCoutsRequete.Serie(Optional.of("PERTES"),
                Optional.of("ANNUELLE")), Optional.of(OCTOBRE), OptionalInt.empty(), Optional.empty());

        // Act
        EvolutionVue evolution = banc.evolution().traiter(parDefaut);

        // Assert
        assertThat(evolution.points()).hasSize(6);
        assertThatThrownBy(() -> banc.evolution().traiter(tropLongue)).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactlyInAnyOrder("rapport", "nombre"));
        assertThatThrownBy(() -> banc.evolution().traiter(tropCourte)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitExporterLeRapportEntierEnCsvEtEnPdf() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "1");
        banc.servir(banc.cafeteria, OCTOBRE, poulet, "1");
        ParametresRapportRequete parametres = parametres("SERVI", "SITE", Optional.empty(), Optional.empty());

        // Act
        List<ExportVue> exports = List.of(banc.export().traiter(new ExporterRapportRequete(banc.locataire, parametres,
                ExporterRapportRequete.Format.CSV, "en-CA")), banc.export().traiter(new ExporterRapportRequete(banc.locataire, parametres,
                ExporterRapportRequete.Format.PDF, "fr-CA")));

        // Assert
        ExportVue csv = exports.get(0);
        ExportVue pdf = exports.get(1);
        assertThat(csv.nomFichier()).isEqualTo("rapport-couts-servi-2026-10-01.csv");
        assertThat(csv.typeMedia()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(csv.contenu()).containsExactly('c');
        assertThat(pdf.nomFichier()).endsWith(".pdf");
        assertThat(pdf.typeMedia()).isEqualTo("application/pdf");
        assertThat(banc.rendu.recu.lignes().elements()).hasSize(2);
        assertThat(banc.rendu.langue).isEqualTo("fr-CA");
        assertThat(csv).isEqualTo(new ExportVue(csv.nomFichier(), csv.typeMedia(), new byte[] {'c'})).hasSameHashCodeAs(
                new ExportVue(csv.nomFichier(), csv.typeMedia(), new byte[] {'c'})).isNotEqualTo(pdf).isNotEqualTo("csv");
        assertThat(csv.toString()).contains("1 octets");
    }

    @Test
    void doitExporterUnRapportVideEtRefuserAuDelaDesLignesExportables() {
        // Arrange
        IntStream.range(0, 5_001).forEach(rang -> banc.servir(banc.camp, OCTOBRE, UUID.randomUUID(), "1"));
        ParametresRapportRequete parRecette = parametres("SERVI", "RECETTE", Optional.empty(), Optional.empty());
        ParametresRapportRequete enDecembre = new ParametresRapportRequete(Optional.of("SERVI"), Optional.of("MENSUELLE"),
                new ParametresRapportRequete.Periodes(Optional.of(BancPilotage.AUJOURDHUI), Optional.empty()), Optional.of("SITE"),
                Optional.empty());

        // Act
        ExportVue vide = banc.export().traiter(new ExporterRapportRequete(banc.locataire, enDecembre, ExporterRapportRequete.Format.CSV,
                "fr-CA"));

        // Assert
        assertThat(vide.contenu()).isNotEmpty();
        assertThat(banc.rendu.recu.lignes().elements()).isEmpty();
        assertThatThrownBy(() -> banc.export().traiter(new ExporterRapportRequete(banc.locataire, parRecette,
                ExporterRapportRequete.Format.CSV, "fr-CA"))).isInstanceOf(RapportTropVaste.class);
    }

    @Test
    void doitTrierLesClesParLibelleLesSansLibelleALaFin() {
        // Arrange
        CleLigne sans = new CleLigne(Optional.of(UUID.fromString("00000000-0000-4000-8000-000000000001")), Optional.empty());
        CleLigne alpha = CleLigne.de(UUID.randomUUID(), Optional.of("alpha"));
        CleLigne beta = CleLigne.de(UUID.randomUUID(), Optional.of("Beta"));

        // Act
        List<CleLigne> triees = java.util.stream.Stream.of(sans, CleLigne.AUCUNE, beta, alpha).sorted(CleLigne.ORDRE).toList();

        // Assert
        assertThat(triees).containsExactly(alpha, beta, CleLigne.AUCUNE, sans);
    }

    private RapportCoutsRequete requete(String rapport, String axe, Optional<LocalDate> periodeB) {
        return new RapportCoutsRequete(banc.locataire, parametres(rapport, axe, periodeB, Optional.empty()), new Pagination(1, 20), "fr-CA");
    }

    private static ParametresRapportRequete parametres(String rapport, String axe, Optional<LocalDate> periodeB, Optional<UUID> site) {
        return new ParametresRapportRequete(Optional.of(rapport), Optional.of("MENSUELLE"),
                new ParametresRapportRequete.Periodes(Optional.of(OCTOBRE), periodeB), Optional.of(axe), site);
    }
}
