package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccesTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.HorizonIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PerimetreTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.UniteIndicateur;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Profils, indicateurs et mesures des tableaux de bord (EF-60, ADR 0141). */
class TableauxDeBordDomaineTest {

    private static final LocalDate JEUDI = LocalDate.of(2026, 12, 3);

    @ParameterizedTest(name = "{0}")
    @MethodSource("periodes")
    void doitFixerLaPeriodeEtLaComparaisonDeChaqueProfil(ProfilTableau profil, Periode attendue, Optional<Periode> comparee) {
        // Act
        Periode periode = profil.periode(JEUDI);

        // Assert
        assertThat(periode).isEqualTo(attendue);
        assertThat(profil.periodeComparee(JEUDI)).isEqualTo(comparee);
    }

    static Stream<Arguments> periodes() {
        Periode decembre = new Periode(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        Optional<Periode> novembre = Optional.of(new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
        return Stream.of(Arguments.of(ProfilTableau.TERRAIN, new Periode(JEUDI, JEUDI), Optional.empty()),
                Arguments.of(ProfilTableau.GESTIONNAIRE, new Periode(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6)),
                        Optional.empty()),
                Arguments.of(ProfilTableau.DIRECTION, decembre, novembre),
                Arguments.of(ProfilTableau.ORGANISATION, decembre, novembre));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("acces")
    void doitOffrirLesProfilsSelonLesLecturesDeLUtilisateur(AccesTableau acces, List<ProfilTableau> attendus) {
        // Act
        List<ProfilTableau> offerts = ProfilTableau.offerts(acces);

        // Assert
        assertThat(offerts).isEqualTo(attendus);
    }

    static Stream<Arguments> acces() {
        return Stream.of(Arguments.of(AccesTableau.AUCUN, List.of()),
                Arguments.of(new AccesTableau(false, true, true), List.of()),
                Arguments.of(new AccesTableau(true, false, false), List.of(ProfilTableau.TERRAIN)),
                Arguments.of(new AccesTableau(true, true, false), List.of(ProfilTableau.TERRAIN, ProfilTableau.GESTIONNAIRE,
                        ProfilTableau.DIRECTION)),
                Arguments.of(new AccesTableau(true, true, true), Arrays.asList(ProfilTableau.values())));
    }

    @Test
    void doitReconnaitreUnProfilParSonNomExact() {
        // Act
        Optional<ProfilTableau> direction = ProfilTableau.parNom("DIRECTION");

        // Assert
        assertThat(direction).contains(ProfilTableau.DIRECTION);
        assertThat(ProfilTableau.parNom("direction")).isEmpty();
        assertThat(ProfilTableau.ORGANISATION.perimetre()).isEqualTo(PerimetreTableau.TENANT);
        assertThat(ProfilTableau.TERRAIN.periodicite().name()).isEqualTo("QUOTIDIENNE");
    }

    @Test
    void doitRetenirLesIndicateursConnusDansLOrdreSansDoublon() {
        // Act
        List<IndicateurPilotage> retenus = IndicateurPilotage.retenus(List.of("PERTES", "RETIRE", "COUTS_SERVIS", "PERTES"));

        // Assert
        assertThat(retenus).containsExactly(IndicateurPilotage.PERTES, IndicateurPilotage.COUTS_SERVIS);
    }

    @Test
    void doitExigerLaLectureDesCoutsPourLesMontantsDeProduction() {
        // Act
        Set<String> permissions = IndicateurPilotage.COUTS_SERVIS.permissions();

        // Assert
        assertThat(permissions).containsExactlyInAnyOrder("pilotage.lire", "cout.lire");
        assertThat(IndicateurPilotage.PERTES.permissions()).isEqualTo(permissions);
        assertThat(IndicateurPilotage.PRESENCES_PREVUES.horizon()).isEqualTo(HorizonIndicateur.JOUR);
        assertThat(IndicateurPilotage.PRESENCES_PREVUES.unite()).isEqualTo(UniteIndicateur.PERSONNES);
        assertThat(IndicateurPilotage.VALEUR_INVENTAIRE.unite()).isEqualTo(UniteIndicateur.MONTANT);
        assertThat(IndicateurPilotage.CYCLES_EN_VALIDATION.permissions()).containsExactly("menu.lire");
    }

    @Test
    void doitPorterLesMemesNomsQueLaCompositionDuSocle() {
        // Act
        List<String> pilotage = Arrays.stream(IndicateurPilotage.values()).map(Enum::name).toList();

        // Assert
        assertThat(pilotage).isEqualTo(Arrays.stream(IndicateurTableau.values()).map(Enum::name).toList());
    }

    @Test
    void doitNeComparerQueLesIndicateursDePeriode() {
        // Act
        boolean periode = HorizonIndicateur.PERIODE.estComparable();

        // Assert
        assertThat(periode).isTrue();
        assertThat(HorizonIndicateur.JOUR.estComparable()).isFalse();
        assertThat(HorizonIndicateur.INSTANT.estComparable()).isFalse();
        assertThat(EtatIndicateur.valueOf("INDISPONIBLE")).isEqualTo(EtatIndicateur.INDISPONIBLE);
    }

    @Test
    void doitSommerLesValeursDesSites() {
        // Arrange
        UUID camp = UUID.randomUUID();
        UUID cafeteria = UUID.randomUUID();

        // Act
        MesureIndicateur mesure = MesureIndicateur.somme(Map.of(camp, new BigDecimal("2"), cafeteria, new BigDecimal("3.5")),
                List.of(new MesureIndicateur.Facteur("F", BigDecimal.ONE)));

        // Assert
        assertThat(mesure.valeurs()).isEqualTo(new MesureIndicateur.Valeurs(Optional.of(new BigDecimal("5.5")), Optional.empty(), false));
        assertThat(mesure.parSite()).containsEntry(camp, new BigDecimal("2"));
        assertThat(mesure.facteurs()).extracting(MesureIndicateur.Facteur::code).containsExactly("F");
    }

    @Test
    void doitValoirZeroSansSite() {
        // Act
        MesureIndicateur mesure = MesureIndicateur.somme(Map.of(), List.of());

        // Assert
        assertThat(mesure.valeurs().valeur()).contains(BigDecimal.ZERO);
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("mesuresIncompletes")
    void doitRefuserUneMesureIncomplete(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> mesuresIncompletes() {
        return Stream.of(
                () -> new MesureIndicateur(null, List.of(), Map.of()),
                () -> new MesureIndicateur(MesureIndicateur.Valeurs.de(BigDecimal.ONE), List.of(), Map.of(), null),
                () -> new MesureIndicateur.Valeurs(null, Optional.empty(), false),
                () -> new MesureIndicateur.Valeurs(Optional.empty(), null, false),
                () -> new MesureIndicateur.Facteur(null, BigDecimal.ONE),
                () -> new MesureIndicateur.Facteur("F", null));
    }

    @Test
    void doitAnnoncerLeSeulBudgetSansLectureEtLeMesurerEnPourcentageALInstant() {
        // Act
        List<IndicateurPilotage> annonces = Arrays.stream(IndicateurPilotage.values()).filter(IndicateurPilotage::estAnnonceSansLecture)
                .toList();

        // Assert
        assertThat(annonces).containsExactly(IndicateurPilotage.BUDGET);
        assertThat(IndicateurPilotage.BUDGET.permissions()).containsExactly("finance.budget.lire");
        assertThat(IndicateurPilotage.BUDGET.unite()).isEqualTo(UniteIndicateur.POURCENTAGE);
        assertThat(IndicateurPilotage.BUDGET.horizon()).isEqualTo(HorizonIndicateur.INSTANT);
        assertThat(new MesureIndicateur(MesureIndicateur.Valeurs.de(BigDecimal.ONE), List.of(), Map.of()).devise()).isEmpty();
    }
}
