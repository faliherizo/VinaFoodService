package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.EvolutionCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ParametresRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RapportCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AchatsPilotageContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ProductionPilotageContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ValorisationInventairePilotageContrat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Pertes consolidées par cause et par catégorie (EF-50) ; faits attribués au prestataire en vigueur à leur date et part du prestataire
 * (EF-14, ENF-24 ; VF-98, ADR 0207).
 */
class RapportsParCauseEtPrestatairePilotageTest {

    private static final LocalDate OCTOBRE = LocalDate.of(2026, 10, 10);
    private static final LocalDate SEIZE_OCTOBRE = LocalDate.of(2026, 10, 16);
    private static final LocalDate FIN_OCTOBRE = LocalDate.of(2026, 10, 31);
    private static final LocalDate NOVEMBRE = LocalDate.of(2026, 11, 10);

    private final BancPilotage banc = new BancPilotage();
    private final UUID nordique = UUID.randomUUID();
    private final UUID poulet = UUID.randomUUID();
    private final UUID pouding = UUID.randomUUID();
    private final UUID surproduction = UUID.randomUUID();

    @Test
    void doitConsoliderLesPertesParCauseDuTenant() {
        // Arrange
        perdreAuCampEtALaCafeteria();

        // Act
        RapportCoutsVue parCause = rapport("PERTES", "CAUSE", Optional.empty(), "en-CA");

        // Assert
        assertThat(parCause.lignes().elements()).extracting(LigneRapportVue::cle, LigneRapportVue::libelle,
                ligne -> ligne.valeurs().a().montant().toPlainString()).containsExactly(
                tuple(Optional.of(banc.refus), Optional.of("Refus des usagers en-CA"), "11.00"),
                tuple(Optional.of(surproduction), Optional.empty(), "6.00"));
        assertThat(parCause.total().valeurs().a().montant()).isEqualByComparingTo("17.00");
    }

    @Test
    void doitConsoliderLesPertesParCategorieDuTenant() {
        // Arrange
        perdreAuCampEtALaCafeteria();

        // Act
        RapportCoutsVue parCategorie = rapport("PERTES", "CATEGORIE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(parCategorie.lignes().elements())
                .extracting(LigneRapportVue::libelle, ligne -> ligne.valeurs().a().quantite().intValueExact())
                .containsExactly(tuple(Optional.of("Retours de cabarets fr-CA"), 7));
    }

    @Test
    void doitComparerLesCausesDeDeuxPeriodes() {
        // Arrange
        ProductionPilotageContrat.Perdu.Classement refus = new ProductionPilotageContrat.Perdu.Classement(banc.retours, banc.refus);
        perdre(banc.camp, OCTOBRE, portionsDePouding("4", "8"), refus);
        perdre(banc.camp, NOVEMBRE, portionsDePouding("1", "2"), refus);

        // Act
        RapportCoutsVue compare = rapport("PERTES", "CAUSE", Optional.of(NOVEMBRE), "fr-CA");

        // Assert
        assertThat(compare.lignes().elements()).singleElement().satisfies(ligne -> {
            assertThat(ligne.valeurs().ecart().orElseThrow().montant()).isEqualByComparingTo("-6.00");
            assertThat(ligne.valeurs().attribution()).isEmpty();
        });
    }

    @Test
    void doitRefuserLaCauseAuRapportDesPortionsServies() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "3");

        // Act
        Throwable refus = catchThrowable(() -> rapport("SERVI", "CAUSE", Optional.empty(), "fr-CA"));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                .containsExactly(new ErreurChamp("axe", "pilotage.rapport.axe-inapplicable")));
    }

    @Test
    void doitAttribuerLesPortionsServiesAuPrestataireDeLeurJour() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.servir(banc.camp, SEIZE_OCTOBRE, poulet, "30");
        banc.servir(banc.cafeteria, OCTOBRE, poulet, "5");
        banc.couts.fixer(banc.camp, new BancPilotage.Couts.Jours(FIN_OCTOBRE, FIN_OCTOBRE), poulet, "2.00");

        // Act
        RapportCoutsVue parPrestataire = rapport("SERVI", "PRESTATAIRE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(parPrestataire.lignes().elements()).extracting(LigneRapportVue::libelle,
                ligne -> ligne.valeurs().a().quantite().intValueExact(), ligne -> ligne.valeurs().a().coutUnitaire())
                .containsExactly(tuple(Optional.of("Nordique"), 30, Optional.of(new BigDecimal("2.00"))),
                        tuple(Optional.of("Services Boréal"), 10, Optional.of(new BigDecimal("2.00"))),
                        tuple(Optional.empty(), 5, Optional.of(new BigDecimal("0.00"))));
        assertThat(parPrestataire.total().valeurs().a().montant()).isEqualByComparingTo("80.00");
        assertThat(parPrestataire.explication().tranches()).isEqualTo(3);
        assertThat(banc.couts.demandes).hasSize(1);
        assertThat(banc.intervallesAffectations).containsExactly(List.of(LocalDate.of(2026, 10, 1), FIN_OCTOBRE));
    }

    @Test
    void doitLireLesAffectationsUneFoisPourLesDeuxPeriodes() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        perdre(banc.camp, OCTOBRE, portionsDePouding("1", "1"), ProductionPilotageContrat.Perdu.COMMUN);
        perdre(banc.camp, NOVEMBRE, portionsDePouding("1", "4"), ProductionPilotageContrat.Perdu.COMMUN);

        // Act
        RapportCoutsVue compare = rapport("PERTES", "PRESTATAIRE", Optional.of(NOVEMBRE), "fr-CA");

        // Assert
        assertThat(banc.intervallesAffectations).containsExactly(List.of(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 30)));
        assertThat(compare.lignes().elements()).extracting(LigneRapportVue::libelle, ligne -> ligne.valeurs().a().montant().toPlainString(),
                ligne -> ligne.valeurs().b().orElseThrow().montant().toPlainString())
                .containsExactly(tuple(Optional.of("Nordique"), "0.00", "4.00"), tuple(Optional.of("Services Boréal"), "1.00", "0.00"));
        assertThat(compare.explication().tranches()).isEqualTo(4);
    }

    @Test
    void doitRefuserLeRapportQuandLesAffectationsAtteignentLeurBorne() {
        // Arrange
        banc.affectations.addAll(affectationsDAutresSites(ReferentielBorne.MAXIMUM));

        // Act
        Throwable refus = catchThrowable(() -> rapport("SERVI", "PRESTATAIRE", Optional.empty(), "fr-CA"));

        // Assert
        assertThat(refus).isInstanceOf(RapportTropVaste.class);
    }

    @Test
    void doitNeLireAucuneAffectationSansAxePrestatairePourLeDonneurDOrdre() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.servir(banc.camp, SEIZE_OCTOBRE, poulet, "30");

        // Act
        RapportCoutsVue parSite = rapport("SERVI", "SITE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(banc.intervallesAffectations).isEmpty();
        assertThat(parSite.explication().tranches()).isZero();
        assertThat(parSite.total().valeurs().a().quantite()).isEqualByComparingTo("40");
    }

    @Test
    void doitNeMontrerAuPrestataireQueLesRecettesServiesDeSesJours() {
        // Arrange
        partDeNordiqueSurUnCampPartage();

        // Act
        RapportCoutsVue parRecette = rapport("SERVI", "RECETTE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(parRecette.lignes().elements()).extracting(ligne -> ligne.cle().orElseThrow(),
                ligne -> ligne.valeurs().a().quantite().intValueExact()).containsExactly(tuple(pouding, 30));
    }

    @Test
    void doitNeMontrerAuPrestataireAucunePerteDesJoursDeSonPredecesseur() {
        // Arrange
        partDeNordiqueSurUnCampPartage();

        // Act
        RapportCoutsVue pertes = rapport("PERTES", "SITE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(pertes.lignes().elements()).isEmpty();
    }

    @Test
    void doitNeNommerAuPrestataireQueLuiMeme() {
        // Arrange
        partDeNordiqueSurUnCampPartage();

        // Act
        RapportCoutsVue parPrestataire = rapport("SERVI", "PRESTATAIRE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(parPrestataire.lignes().elements()).extracting(LigneRapportVue::libelle).containsExactly(Optional.of("Nordique"));
    }

    @Test
    void doitNeCompterAuPrestataireQueLesRepasEcartesDeSesJours() {
        // Arrange
        partDeNordiqueSurUnCampPartage();
        banc.exclusions.exclure(banc.locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, banc.camp, OCTOBRE, banc.diner));
        banc.exclusions.exclure(banc.locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, banc.camp, SEIZE_OCTOBRE.plusDays(1),
                banc.diner));

        // Act
        RapportCoutsVue parSite = rapport("SERVI", "SITE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(parSite.explication().lacunes().repasExclus()).isEqualTo(1);
    }

    @Test
    void doitNeRienMontrerSansPartNiLireLesAffectations() {
        // Arrange
        banc.part = new PartBudget.Aucune();
        banc.servir(banc.camp, OCTOBRE, poulet, "10");

        // Act
        RapportCoutsVue rapport = rapport("SERVI", "SITE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(rapport.lignes().elements()).isEmpty();
        assertThat(rapport.total().valeurs().a().montant()).isEqualByComparingTo("0");
        assertThat(banc.intervallesAffectations).isEmpty();
    }

    @Test
    void doitLimiterLEvolutionALaPartDuPrestataire() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        banc.part = new PartBudget.DuPrestataire(banc.prestataire);
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.servir(banc.camp, SEIZE_OCTOBRE, poulet, "30");
        banc.couts.fixer(banc.camp, new BancPilotage.Couts.Jours(FIN_OCTOBRE, FIN_OCTOBRE), poulet, "1.00");

        // Act
        EvolutionVue evolution = banc.evolution().traiter(new EvolutionCoutsRequete(banc.locataire, new EvolutionCoutsRequete.Serie(
                Optional.of("SERVI"), Optional.of("MENSUELLE")), Optional.of(OCTOBRE), OptionalInt.of(3), Optional.empty()));

        // Assert
        assertThat(evolution.points().getLast().valeurs().montant()).isEqualByComparingTo("10.00");
    }

    @Test
    void doitDecouperLesAchatsParPrestataire() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        UUID farine = UUID.randomUUID();
        recevoir(farine, OCTOBRE, "100");
        recevoir(farine, SEIZE_OCTOBRE, "40");

        // Act
        RapportCoutsVue achats = rapport("ACHATS", "PRESTATAIRE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(achats.lignes().elements()).extracting(LigneRapportVue::libelle, ligne -> ligne.valeurs().a().montant().toPlainString())
                .containsExactly(tuple(Optional.of("Nordique"), "40.00"), tuple(Optional.of("Services Boréal"), "100.00"));
    }

    @Test
    void doitDecouperLeCoutParConviveParPrestataire() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        inscrire("SORTIE_PRODUCTION", "-60", "2026-10-12T12:00:00Z");
        inscrire("SORTIE_PRODUCTION", "-90", "2026-10-20T12:00:00Z");
        banc.presences.presenceReelle(banc.locataire, banc.camp, OCTOBRE, 6);
        banc.presences.presenceReelle(banc.locataire, banc.camp, SEIZE_OCTOBRE.plusDays(4), 9);

        // Act
        RapportCoutsVue coutConvive = rapport("COUT_CONVIVE", "PRESTATAIRE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(coutConvive.lignes().elements())
                .extracting(LigneRapportVue::libelle, ligne -> ligne.valeurs().a().coutUnitaire().orElseThrow().toPlainString())
                .containsExactly(tuple(Optional.of("Nordique"), "10.00"), tuple(Optional.of("Services Boréal"), "10.00"));
    }

    @Test
    void doitAttribuerLaValeurDInventaireAuPrestataireDuJourDeReference() {
        // Arrange
        changerDePrestataireLe(SEIZE_OCTOBRE);
        inscrire("ENTREE", "200", "2026-10-05T12:00:00Z");

        // Act
        RapportCoutsVue valeur = rapport("VALEUR_INVENTAIRE", "PRESTATAIRE", Optional.empty(), "fr-CA");

        // Assert
        assertThat(valeur.lignes().elements()).extracting(LigneRapportVue::libelle, ligne -> ligne.valeurs().a().montant().toPlainString())
                .containsExactly(tuple(Optional.of("Nordique"), "200.00"));
    }

    private void perdreAuCampEtALaCafeteria() {
        perdre(banc.camp, OCTOBRE, portionsDePouding("4", "8"), new ProductionPilotageContrat.Perdu.Classement(banc.retours, banc.refus));
        perdre(banc.camp, OCTOBRE.plusDays(1), portionsDePouding("2", "6"),
                new ProductionPilotageContrat.Perdu.Classement(banc.retours, surproduction));
        perdre(banc.cafeteria, OCTOBRE, portionsDePouding("1", "3"),
                new ProductionPilotageContrat.Perdu.Classement(banc.retours, banc.refus));
    }

    /** Nordique relève Services Boréal au camp le 16 octobre ; la personne est rattachée à Nordique. */
    private void partDeNordiqueSurUnCampPartage() {
        changerDePrestataireLe(SEIZE_OCTOBRE);
        banc.part = new PartBudget.DuPrestataire(nordique);
        banc.servir(banc.camp, OCTOBRE, poulet, "10");
        banc.servir(banc.camp, SEIZE_OCTOBRE, pouding, "30");
        banc.servir(banc.cafeteria, SEIZE_OCTOBRE, pouding, "7");
        perdre(banc.camp, OCTOBRE, portionsDePouding("1", "9"), ProductionPilotageContrat.Perdu.COMMUN);
    }

    private static List<AffectationPilotageVue> affectationsDAutresSites(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> new AffectationPilotageVue(UUID.randomUUID(), UUID.randomUUID(),
                "Prestataire " + rang, LocalDate.of(2020, 1, 1), Optional.empty())).toList();
    }

    private void changerDePrestataireLe(LocalDate jour) {
        banc.affectations.clear();
        banc.affectations.add(new AffectationPilotageVue(banc.camp, banc.prestataire, "Services Boréal", LocalDate.of(2020, 1, 1),
                Optional.of(jour)));
        banc.affectations.add(new AffectationPilotageVue(banc.camp, nordique, "Nordique", jour, Optional.empty()));
    }

    private void perdre(UUID site, LocalDate jour, ProductionPilotageContrat.Perdu.Detail detail,
                        ProductionPilotageContrat.Perdu.Classement classement) {
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(site, jour, Optional.empty(), pouding, detail,
                classement));
    }

    private static ProductionPilotageContrat.Perdu.Detail portionsDePouding(String portions, String valeur) {
        return new ProductionPilotageContrat.Perdu.Detail(true, "Pouding", new BigDecimal(portions), Optional.of(new BigDecimal(valeur)),
                false);
    }

    private void recevoir(UUID denree, LocalDate jour, String montant) {
        banc.achats.recevoir(banc.locataire, new AchatsPilotageContrat.Recu(banc.camp, banc.fournisseur, denree, jour, BigDecimal.ONE,
                new BigDecimal(montant)));
    }

    private void inscrire(String nature, String valeur, String instant) {
        banc.valorisation.inscrire(banc.locataire, new ValorisationInventairePilotageContrat.Mouvement(banc.camp, nature,
                new BigDecimal(valeur), Instant.parse(instant)));
    }

    private RapportCoutsVue rapport(String type, String axe, Optional<LocalDate> periodeB, String langue) {
        return banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, new ParametresRapportRequete(Optional.of(type),
                Optional.of("MENSUELLE"), new ParametresRapportRequete.Periodes(Optional.of(OCTOBRE), periodeB), Optional.of(axe),
                Optional.empty()), new Pagination(1, 20), langue));
    }
}
