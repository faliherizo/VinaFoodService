package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AffectationPrestataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AffectationsPrestataires;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** Tranches de prestataire d'une période de rapport (VF-98, ADR 0207). */
class AffectationsPrestatairesTest {

    private static final Periode NOVEMBRE = new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final LocalDate SEIZE = LocalDate.of(2026, 11, 16);
    private static final PartBudget TOUT = new PartBudget.SiteEntier();
    private static final Periode ANNEE = new Periode(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));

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
    void doitNeRienGarderSansPart() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, SEIZE, Optional.empty())));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp), new PartBudget.Aucune());

        // Assert
        assertThat(tranches).isEmpty();
    }

    @Test
    void doitNeGarderAuPrestataireAucunJourSansPrestataire() {
        // Arrange
        AffectationsPrestataires affectations = new AffectationsPrestataires(List.of(
                new AffectationPrestataire(camp, boreal, SEIZE, Optional.empty())));

        // Act
        List<Tranche> tranches = affectations.tranches(NOVEMBRE, Set.of(camp), new PartBudget.DuPrestataire(boreal));

        // Assert
        assertThat(tranches).extracting(Tranche::periode).containsExactly(new Periode(SEIZE, NOVEMBRE.fin()));
    }

    @Test
    void doitRefuserAuDelaDuPlafondDeTranches() {
        // Arrange
        List<AffectationPrestataire> lues = echelonnees(AffectationsPrestataires.TRANCHES_MAX);
        AffectationsPrestataires affectations = new AffectationsPrestataires(lues);
        Set<UUID> sites = sites(lues);

        // Act & Assert
        assertThatThrownBy(() -> affectations.tranches(ANNEE, sites, TOUT)).isInstanceOf(RapportTropVaste.class);
    }

    @Test
    void doitAdmettreExactementLePlafondDeTranches() {
        // Arrange
        List<AffectationPrestataire> lues = echelonnees(AffectationsPrestataires.TRANCHES_MAX / 2);
        AffectationsPrestataires affectations = new AffectationsPrestataires(lues);

        // Act
        List<Tranche> tranches = affectations.tranches(ANNEE, sites(lues), TOUT);

        // Assert
        assertThat(tranches).hasSize(AffectationsPrestataires.TRANCHES_MAX);
    }

    @Test
    void doitRefuserUneAffectationQuiFinitAvantDeCommencer() {
        // Act & Assert
        assertThatThrownBy(() -> new AffectationPrestataire(camp, boreal, SEIZE, Optional.of(SEIZE)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"-1, false", "0, true", "1, true", "2, false"})
    void doitDireSiUneAffectationCouvreUnJourFinExclue(long decalage, boolean attendu) {
        // Arrange
        AffectationPrestataire affectation = new AffectationPrestataire(camp, boreal, SEIZE, Optional.of(SEIZE.plusDays(2)));

        // Act
        boolean couvert = affectation.couvre(SEIZE.plusDays(decalage));

        // Assert
        assertThat(couvert).isEqualTo(attendu);
    }

    @Test
    void doitRefuserUnPrestataireAttribueHorsDesSitesDeLaTranche() {
        // Act & Assert
        assertThatThrownBy(() -> new Tranche(NOVEMBRE, Set.of(camp), Map.of(cafeteria, boreal)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"-1, false", "0, true", "1, true", "2, false"})
    void doitDireSiUneTrancheContientUnJourFinIncluse(long decalage, boolean attendu) {
        // Arrange
        Tranche tranche = Tranche.entiere(new Periode(SEIZE, SEIZE.plusDays(1)), Set.of(camp));

        // Act
        boolean contenu = tranche.contient(SEIZE.plusDays(decalage));

        // Assert
        assertThat(contenu).isEqualTo(attendu);
    }

    /** Un site par affectation, chacune commençant un jour après la précédente : deux tranches par site sur l'année. */
    private List<AffectationPrestataire> echelonnees(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> new AffectationPrestataire(UUID.randomUUID(), boreal,
                ANNEE.debut().plusDays(rang + 1L), Optional.empty())).toList();
    }

    private static Set<UUID> sites(List<AffectationPrestataire> affectations) {
        return affectations.stream().map(AffectationPrestataire::site).collect(Collectors.toSet());
    }
}
