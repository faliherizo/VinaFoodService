package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.EvolutionCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ParametresRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RapportCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.BornesJournee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAchats;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CleLigne;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.Consolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FaitRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LectureTranche;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ParametresRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PresencesConvivesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AchatsPilotageContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ValorisationInventairePilotageContrat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Rapports comptables (VF-51 ; EF-13 à EF-16) : achats reçus, valeur d'inventaire en fin de période, coût par convive ; axes admis,
 * portée des modules sources, bornes, facteurs publiés, évolution.
 */
class RapportsComptablesPilotageTest {

    private static final LocalDate OCTOBRE = LocalDate.of(2026, 10, 10);
    private static final LocalDate NOVEMBRE = LocalDate.of(2026, 11, 10);

    private final BancPilotage banc = new BancPilotage();
    private final UUID farine = UUID.randomUUID();
    private final UUID sucre = UUID.randomUUID();

    @Test
    void doitComparerLesAchatsParFournisseurEtParFamilleSansAttribution() {
        // Arrange
        banc.achats.classer(banc.locataire, farine, banc.farineux);
        recevoir(banc.camp, farine, OCTOBRE, "100");
        recevoir(banc.camp, sucre, NOVEMBRE, "30");
        recevoir(banc.cafeteria, farine, NOVEMBRE, "90");

        // Act
        List<RapportCoutsVue> rapports = List.of(rapport("ACHATS", "FOURNISSEUR", Optional.of(NOVEMBRE)),
                rapport("ACHATS", "FAMILLE", Optional.of(NOVEMBRE)), rapport("ACHATS", "RECETTE", Optional.empty()));

        // Assert
        RapportCoutsVue parFournisseur = rapports.get(0);
        RapportCoutsVue parFamille = rapports.get(1);
        RapportCoutsVue parDenree = rapports.get(2);
        assertThat(parFournisseur.lignes().elements()).singleElement().satisfies(ligne -> {
            assertThat(ligne.libelle()).contains("Fournisseur Nord");
            assertThat(ligne.valeurs().a().montant()).isEqualByComparingTo("100");
            assertThat(ligne.valeurs().b().orElseThrow().montant()).isEqualByComparingTo("120");
            assertThat(ligne.valeurs().ecart().orElseThrow().montant()).isEqualByComparingTo("20");
            assertThat(ligne.valeurs().attribution()).isEmpty();
            assertThat(ligne.valeurs().a().coutUnitaire()).isEmpty();
        });
        assertThat(parFamille.lignes().elements()).extracting(LigneRapportVue::libelle)
                .containsExactly(Optional.of("Farineux fr-CA"), Optional.empty());
        assertThat(parDenree.lignes().elements()).extracting(ligne -> ligne.cle().orElseThrow()).containsExactly(farine);
    }

    @Test
    void doitRefuserDesAchatsAuDelaDeLaBorne() {
        // Arrange
        CalculAchats debordee = debordee();

        // Act & Assert
        assertThatThrownBy(() -> debordee.lire(banc.locataire, trancheDOctobre(Set.of(banc.camp))))
                .isInstanceOf(RapportTropVaste.class);
    }

    @Test
    void doitNeRienLireDesAchatsSansSite() {
        // Arrange
        CalculAchats debordee = debordee();

        // Act
        CalculRapport.Faits faits = debordee.lire(banc.locataire, trancheDOctobre(Set.of()));

        // Assert
        assertThat(faits.faits()).isEmpty();
    }

    @Test
    void doitValoriserLInventaireALaFinDeChaquePeriodeAuFuseauDuTenant() {
        // Arrange
        // fin d'octobre à Toronto : 1er novembre 04:00 UTC ; la période en cours (décembre) s'arrête à la fin d'aujourd'hui
        inscrire(banc.camp, "ENTREE", "200", "2026-10-15T12:00:00Z");
        inscrire(banc.camp, "SORTIE_PRODUCTION", "-50", "2026-11-01T03:59:00Z");
        inscrire(banc.camp, "ENTREE", "10", "2026-11-01T04:00:00Z");
        inscrire(banc.camp, "ENTREE", "5", "2026-12-06T04:59:00Z");
        inscrire(banc.camp, "ENTREE", "1000", "2026-12-06T05:00:00Z");

        // Act
        RapportCoutsVue rapport = rapport("VALEUR_INVENTAIRE", "SITE", Optional.of(BancPilotage.AUJOURDHUI));

        // Assert
        assertThat(rapport.lignes().elements()).singleElement().satisfies(ligne -> {
            assertThat(ligne.libelle()).contains("Camp Lac-Vert");
            assertThat(ligne.valeurs().a().montant()).isEqualByComparingTo("150");
            assertThat(ligne.valeurs().b().orElseThrow().montant()).isEqualByComparingTo("165");
            assertThat(ligne.valeurs().a().estPartiel()).isFalse();
        });
        assertThat(rapport.explication().referenceB()).contains(BancPilotage.AUJOURDHUI);
    }

    @Test
    void doitDiviserLesDenreesConsommeesParLesPresencesEtSignalerLesPresencesPrevues() {
        // Arrange
        inscrire(banc.camp, "SORTIE_PRODUCTION", "-300", "2026-10-05T12:00:00Z");
        inscrire(banc.camp, "PERTE", "-20", "2026-10-06T12:00:00Z");
        inscrire(banc.cafeteria, "SORTIE_PRODUCTION", "-90", "2026-10-07T12:00:00Z");
        LocalDate.of(2026, 10, 1).datesUntil(LocalDate.of(2026, 11, 1))
                .forEach(jour -> banc.presences.presenceReelle(banc.locataire, banc.camp, jour, 5));
        banc.presences.presenceReelle(banc.locataire, banc.cafeteria, LocalDate.of(2026, 10, 1), 30);
        banc.presences.cedule(banc.locataire, banc.cafeteria, 1, LocalDate.of(2026, 10, 30));

        // Act
        List<RapportCoutsVue> rapports = List.of(rapport("COUT_CONVIVE", "SITE", Optional.empty()),
                rapport("COUT_CONVIVE", "ORGANISATION", Optional.empty()));

        // Assert
        RapportCoutsVue parSite = rapports.get(0);
        RapportCoutsVue organisation = rapports.get(1);
        assertThat(parSite.lignes().elements()).extracting(ligne -> ligne.libelle().orElseThrow(),
                        ligne -> ligne.valeurs().a().coutUnitaire().orElseThrow(), ligne -> ligne.valeurs().a().estPartiel())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Cafétéria Centre-Nord", new BigDecimal("2.65"), true),
                        org.assertj.core.groups.Tuple.tuple("Camp Lac-Vert", new BigDecimal("2.06"), false));
        assertThat(parSite.explication().lacunes().joursPresencesPrevues()).isEqualTo(30);
        assertThat(organisation.total().valeurs().a().quantite()).isEqualByComparingTo("189");
        assertThat(organisation.total().valeurs().a().montant()).isEqualByComparingTo("410.00");
    }

    @Test
    void doitSuivreLEvolutionDuCoutParConvive() {
        // Arrange
        inscrire(banc.camp, "SORTIE_PRODUCTION", "-100", "2026-11-10T12:00:00Z");
        banc.presences.presenceReelle(banc.locataire, banc.camp, LocalDate.of(2026, 11, 10), 50);

        // Act
        EvolutionVue evolution = banc.evolution().traiter(new EvolutionCoutsRequete(banc.locataire,
                new EvolutionCoutsRequete.Serie(Optional.of("COUT_CONVIVE"), Optional.of("MENSUELLE")), Optional.empty(),
                OptionalInt.of(2), Optional.of(banc.camp)));

        // Assert
        assertThat(evolution.points()).extracting(point -> point.valeurs().montant()).containsExactly(new BigDecimal("100.00"),
                new BigDecimal("0.00"));
        assertThat(evolution.points().getFirst().valeurs().estPartiel()).isTrue();
    }

    @Test
    void doitRefuserUnAxeQueLeRapportNAdmetPas() {
        // Act & Assert
        assertThatThrownBy(() -> rapport("ACHATS", "MENU", Optional.empty()))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("axe", "pilotage.rapport.axe-inapplicable")));
    }

    @Test
    void doitRefuserLeFournisseurALaValeurDInventaire() {
        // Act & Assert
        assertThatThrownBy(() -> rapport("VALEUR_INVENTAIRE", "FOURNISSEUR", Optional.empty()))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitExigerLaLectureDuModuleSourceSurLeSite() {
        // Arrange
        banc.sitesSource = Optional.of(Set.of(banc.camp));
        recevoir(banc.camp, farine, OCTOBRE, "10");
        recevoir(banc.cafeteria, farine, OCTOBRE, "20");

        // Act
        RapportCoutsVue achats = rapport("ACHATS", "SITE", Optional.empty());

        // Assert
        assertThat(achats.lignes().elements()).extracting(ligne -> ligne.libelle().orElseThrow()).containsExactly("Camp Lac-Vert");
        assertThat(LecturesRapport.supplementaires(TypeRapport.ACHATS)).containsExactly("approvisionnement.lire");
        assertThat(LecturesRapport.supplementaires(TypeRapport.COUT_CONVIVE)).containsExactly("inventaire.lire");
        assertThat(LecturesRapport.supplementaires(TypeRapport.SERVI)).isEmpty();
        assertThatThrownBy(() -> rapport("ACHATS", "ORGANISATION", Optional.empty()))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("axe", "pilotage.rapport.axe-hors-portee")));
        assertThatThrownBy(() -> banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, parametres("VALEUR_INVENTAIRE", "SITE",
                Optional.empty(), Optional.of(banc.cafeteria)), new Pagination(1, 20), "fr-CA")))
                .isInstanceOf(SitePilotageIntrouvable.class);
    }

    @Test
    void doitNeRienLireQuandAucunSiteNOuvreLeModuleSource() {
        // Arrange
        banc.sitesSource = Optional.of(Set.of());
        inscrire(banc.camp, "ENTREE", "10", "2026-10-02T12:00:00Z");

        // Act
        List<RapportCoutsVue> rapports = List.of(rapport("VALEUR_INVENTAIRE", "SITE", Optional.of(NOVEMBRE)),
                rapport("COUT_CONVIVE", "SITE", Optional.of(NOVEMBRE)), rapport("ACHATS", "SITE", Optional.of(NOVEMBRE)));

        // Assert
        assertThat(rapports).allSatisfy(rapport -> assertThat(rapport.lignes().elements()).isEmpty());
    }

    @Test
    void doitSignalerUnRapportComptableSansCalculInscrit() {
        // Arrange
        CalculRapport incomplet = new CalculRapport(banc.production, banc.couts, new DonneesExcluesMemoire(), Map.of(), banc.decoupage());
        ParametresRapport parametres = new ParametresRapport(TypeRapport.ACHATS, Periodicite.MENSUELLE,
                new ParametresRapport.Periodes(new Periode(OCTOBRE, OCTOBRE), Optional.empty()), AxeConsolidation.SITE, Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> incomplet.expliques(banc.locataire, parametres, Set.of(banc.camp), BancPilotage.AUJOURDHUI))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doitClasserSansFournisseurNiFamilleUnFaitQuiNEstPasUnAchat() {
        // Arrange
        FaitRapport servi = new FaitRapport(new FaitRapport.Origine(banc.camp, Optional.empty(), farine), "Mets", Contribution.NULLE);
        Consolidation.Libelles libelles = new Consolidation.Libelles(Map.of(), Map.of(), Map.of());

        // Act
        List<Map<CleLigne, Contribution>> consolidations = List.of(
                new Consolidation(AxeConsolidation.FOURNISSEUR, libelles).consolider(List.of(servi)),
                new Consolidation(AxeConsolidation.FAMILLE, libelles).consolider(List.of(servi)));

        // Assert
        assertThat(consolidations).allSatisfy(consolidation -> assertThat(consolidation).containsOnlyKeys(CleLigne.AUCUNE));
        assertThat(libelles.achats()).isEqualTo(Consolidation.Achats.AUCUN);
    }

    @Test
    void doitBornerUneJourneeAuFuseauDuTenant() {
        // Arrange
        BornesJournee journees = new BornesJournee(ZoneId.of("America/Toronto"));

        // Act
        List<Instant> bornes = List.of(journees.debutDu(LocalDate.of(2026, 7, 1)), journees.finDu(LocalDate.of(2026, 12, 31)));

        // Assert
        assertThat(bornes).containsExactly(Instant.parse("2026-07-01T04:00:00Z"), Instant.parse("2027-01-01T05:00:00Z"));
    }

    @Test
    void doitTotaliserLesPresencesReellesEtPrevues() {
        // Act
        BigDecimal total = new PresencesConvivesPilotageVue(3, 2, 1).total();

        // Assert
        assertThat(total).isEqualByComparingTo("5");
    }

    @ParameterizedTest
    @CsvSource({"-1, 0, 0", "0, -1, 0", "0, 0, -1"})
    void doitRefuserDesPresencesNegatives(long reelles, long prevues, int joursPrevus) {
        // Act & Assert
        assertThatThrownBy(() -> new PresencesConvivesPilotageVue(reelles, prevues, joursPrevus))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private CalculAchats debordee() {
        List<AchatPilotageVue> trop = Collections.nCopies(20_001, new AchatPilotageVue(banc.camp,
                new AchatPilotageVue.Provenance(banc.fournisseur, Optional.empty()), new AchatPilotageVue.Denree(farine, "Farine"),
                BigDecimal.ONE));
        return new CalculAchats((locataire, fenetre) -> trop);
    }

    private static LectureTranche trancheDOctobre(Set<UUID> sites) {
        return new LectureTranche(Tranche.entiere(new Periode(OCTOBRE.withDayOfMonth(1), OCTOBRE.withDayOfMonth(31)), sites),
                OCTOBRE.withDayOfMonth(31), false);
    }

    private void recevoir(UUID site, UUID denree, LocalDate jour, String montant) {
        banc.achats.recevoir(banc.locataire, new AchatsPilotageContrat.Recu(site, banc.fournisseur, denree, jour, BigDecimal.ONE,
                new BigDecimal(montant)));
    }

    private void inscrire(UUID site, String nature, String valeur, String instant) {
        banc.valorisation.inscrire(banc.locataire, new ValorisationInventairePilotageContrat.Mouvement(site, nature,
                new BigDecimal(valeur), Instant.parse(instant)));
    }

    private RapportCoutsVue rapport(String type, String axe, Optional<LocalDate> periodeB) {
        return banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, parametres(type, axe, periodeB, Optional.empty()),
                new Pagination(1, 20), "fr-CA"));
    }

    private static ParametresRapportRequete parametres(String rapport, String axe, Optional<LocalDate> periodeB, Optional<UUID> site) {
        return new ParametresRapportRequete(Optional.of(rapport), Optional.of("MENSUELLE"),
                new ParametresRapportRequete.Periodes(Optional.of(OCTOBRE), periodeB), Optional.of(axe), site);
    }
}
