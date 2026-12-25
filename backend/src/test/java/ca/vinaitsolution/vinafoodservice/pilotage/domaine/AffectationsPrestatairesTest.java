package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AffectationPrestataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AffectationsPrestataires;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** Tranches de prestataire d'une période de rapport (VF-98, ADR 0207). */
class AffectationsPrestatairesTest {

    private static final Periode NOVEMBRE = new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final LocalDate SEIZE = LocalDate.of(2026, 11, 16);
    private static final PartBudget TOUT = new PartBudget.SiteEntier();

    private final UUID camp = UUID.randomUUID();
    private final UUID cafeteria = UUID.randomUUID();
    private final UUID boreal = UUID.randomUUID();
    private final UUID nordique = UUID.randomUUID();

    @Test
    void doitRendreUneTrancheSansPrestatairePourUnSiteJamaisDesservi() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of());

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp), TOUT);

        // Assert
        assertThat(tranches).containsExactly(new Tranche(NOVEMBRE, Set.of(camp), Map.of()));
        assertThat(tranches.getFirst().prestataire(camp)).isEmpty();
    }

    @Test
    void doitRegrouperLesSitesDontLePrestataireNeChangePas() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, LocalDate.of(2020, 1, 1), Optional.empty()),
                new AffectationPrestataire(cafeteria, nordique, LocalDate.of(2021, 1, 1), Optional.of(LocalDate.of(2026, 12, 1)))));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp, cafeteria), TOUT);

        // Assert
        assertThat(tranches).containsExactly(new Tranche(NOVEMBRE, Set.of(camp, cafeteria), Map.of(camp, boreal, cafeteria, nordique)));
    }

    @Test
    void doitCouperLaPeriodeAuJourDuChangementDePrestataire() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, LocalDate.of(2020, 1, 1), Optional.of(SEIZE)),
                new AffectationPrestataire(camp, nordique, SEIZE, Optional.empty())));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp), TOUT);

        // Assert
        assertThat(tranches).containsExactly(
                new Tranche(new Periode(NOVEMBRE.debut(), SEIZE.minusDays(1)), Set.of(camp), Map.of(camp, boreal)),
                new Tranche(new Periode(SEIZE, NOVEMBRE.fin()), Set.of(camp), Map.of(camp, nordique)));
    }

    @Test
    void doitLaisserSansPrestataireLesJoursEntreDeuxAffectationsEtFusionnerUneAffectationRenouvelee() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, LocalDate.of(2026, 11, 5), Optional.of(LocalDate.of(2026, 11, 10))),
                new AffectationPrestataire(camp, boreal, LocalDate.of(2026, 11, 10), Optional.of(LocalDate.of(2026, 11, 20))),
                new AffectationPrestataire(camp, nordique, LocalDate.of(2026, 12, 3), Optional.empty())));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp), TOUT);

        // Assert
        assertThat(tranches).extracting(Tranche::periode, tranche -> tranche.prestataire(camp)).containsExactly(
                tuple(new Periode(NOVEMBRE.debut(), LocalDate.of(2026, 11, 4)), Optional.empty()),
                tuple(new Periode(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 19)), Optional.of(boreal)),
                tuple(new Periode(LocalDate.of(2026, 11, 20), NOVEMBRE.fin()), Optional.empty()));
    }

    @Test
    void doitDonnerLesJoursCommunsAuPrestataireArriveLePlusTard() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, nordique, SEIZE, Optional.empty()),
                new AffectationPrestataire(camp, boreal, LocalDate.of(2020, 1, 1), Optional.empty())));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp), TOUT);

        // Assert
        assertThat(tranches).extracting(tranche -> tranche.prestataire(camp)).containsExactly(Optional.of(boreal), Optional.of(nordique));
    }

    @Test
    void doitNeGarderQueLesJoursDuPrestataireDeLaPersonne() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, LocalDate.of(2020, 1, 1), Optional.of(SEIZE)),
                new AffectationPrestataire(camp, nordique, SEIZE, Optional.empty()),
                new AffectationPrestataire(cafeteria, boreal, LocalDate.of(2020, 1, 1), Optional.empty())));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp, cafeteria), new PartBudget.DuPrestataire(nordique));

        // Assert
        assertThat(tranches).containsExactly(new Tranche(new Periode(SEIZE, NOVEMBRE.fin()), Set.of(camp), Map.of(camp, nordique)));
    }

    @Test
    void doitNeRienGarderSansPartNiLesJoursSansPrestatairePourUnPrestataire() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, SEIZE, Optional.empty())));

        // Act
        List<List<Tranche>> tranches = List.of(affectations.tranches(NOVEMBRE, Set.of(camp), new PartBudget.Aucune()),
                affectations.tranches(NOVEMBRE, Set.of(camp), new PartBudget.DuPrestataire(boreal)));

        // Assert
        assertThat(tranches.getFirst()).isEmpty();
        assertThat(tranches.getLast()).extracting(Tranche::periode).containsExactly(new Periode(SEIZE, NOVEMBRE.fin()));
    }

    @Test
    void doitRefuserAuDelaDuPlafondDeTranches() {
        // Arrange
        List<AffectationPrestataire> lues = new ArrayList<>();
        Set<UUID> sites = new HashSet<>();
        Periode annee = new Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        for (int rang = 0; rang < AffectationsPrestataires.TRANCHES_MAX; rang++) {
            UUID site = UUID.randomUUID();
            sites.add(site);
            lues.add(new AffectationPrestataire(site, boreal, annee.debut().plusDays(rang + 1L), Optional.empty()));
        }
        AffectationsPrestataires affectations = new AffectationsPrestataires(lues);

        // Act & Assert
        assertThatThrownBy(() -> affectations.tranches(annee, sites, TOUT)).isInstanceOf(RapportTropVaste.class);
    }

    @Test
    void doitAdmettreExactementLePlafondDeTranches() {
        // Arrange
        List<AffectationPrestataire> lues = new ArrayList<>();
        Set<UUID> sites = new HashSet<>();
        Periode annee = new Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        for (int rang = 0; rang < AffectationsPrestataires.TRANCHES_MAX / 2; rang++) {
            UUID site = UUID.randomUUID();
            sites.add(site);
            lues.add(new AffectationPrestataire(site, boreal, annee.debut().plusDays(rang + 1L), Optional.empty()));
        }

        // Act
        List<Tranche> tranches = new AffectationsPrestataires(lues).tranches(annee, sites, TOUT);

        // Assert
        assertThat(tranches).hasSize(AffectationsPrestataires.TRANCHES_MAX);
    }

    @Test
    void doitRefuserUneAffectationQuiFinitAvantDeCommencer() {
        // Act & Assert
        assertThatThrownBy(() -> new AffectationPrestataire(camp, boreal, SEIZE, Optional.of(SEIZE)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitDireSiUneAffectationCouvreUnJour() {
        // Arrange
        AffectationPrestataire affectation = new AffectationPrestataire(camp, boreal, SEIZE, Optional.of(SEIZE.plusDays(2)));

        // Act
        List<Boolean> couverts = List.of(affectation.couvre(SEIZE.minusDays(1)), affectation.couvre(SEIZE),
                affectation.couvre(SEIZE.plusDays(1)), affectation.couvre(SEIZE.plusDays(2)));

        // Assert
        assertThat(couverts).containsExactly(false, true, true, false);
    }

    @Test
    void doitRefuserUnPrestataireAttribueHorsDesSitesDeLaTranche() {
        // Act & Assert
        assertThatThrownBy(() -> new Tranche(NOVEMBRE, Set.of(camp), Map.of(cafeteria, boreal)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitDireSiUneTrancheContientUnJour() {
        // Arrange
        Tranche tranche = Tranche.entiere(new Periode(SEIZE, SEIZE.plusDays(1)), Set.of(camp));

        // Act
        List<Boolean> contenus = List.of(tranche.contient(SEIZE.minusDays(1)), tranche.contient(SEIZE),
                tranche.contient(SEIZE.plusDays(1)), tranche.contient(SEIZE.plusDays(2)));

        // Assert
        assertThat(contenus).containsExactly(false, true, true, false);
    }
}
