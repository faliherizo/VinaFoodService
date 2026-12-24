package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ChangementAppartenance;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AppartenanceModifieeEntreTemps;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.SuccessionAppartenances;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Appartenance datée et rattachement positif au donneur d'ordre (VF-85, ADR 0201). */
class AppartenanceDateeDomaineTest {

    private static final LocalDate JANVIER = LocalDate.of(2026, 1, 5);
    private static final LocalDate JUILLET = LocalDate.of(2026, 7, 1);
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UtilisateurId CHEFFE = new UtilisateurId(UUID.randomUUID());
    private static final CibleAppartenance DONNEUR_ORDRE = new CibleAppartenance.DonneurDOrdre();
    private static final CibleAppartenance BOREALE = new CibleAppartenance.Partenaire(new OrganisationPartenaireId(UUID.randomUUID()));

    @Test
    void doitCouvrirDuPremierJourInclusAuJourDeFinExclu() {
        // Arrange
        PeriodeAppartenance periode = new PeriodeAppartenance(JANVIER, Optional.of(JUILLET));

        // Act
        List<Boolean> couverts = Stream.of(JANVIER.minusDays(1), JANVIER, JUILLET.minusDays(1), JUILLET).map(periode::couvre).toList();

        // Assert
        assertThat(couverts).containsExactly(false, true, true, false);
    }

    @Test
    void doitCouvrirSansFinToutJourDepuisLeDebut() {
        // Arrange
        PeriodeAppartenance periode = PeriodeAppartenance.depuis(JANVIER);

        // Act
        List<Boolean> couverts = Stream.of(JANVIER.minusDays(1), JANVIER, JUILLET.plusYears(10)).map(periode::couvre).toList();

        // Assert
        assertThat(couverts).containsExactly(false, true, true);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void doitRefuserUnePeriodeVide(int decalage) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PeriodeAppartenance(JANVIER, Optional.of(JANVIER.plusDays(decalage))));
    }

    @Test
    void doitAccepterUnePeriodeDUnJour() {
        // Act
        PeriodeAppartenance periode = new PeriodeAppartenance(JANVIER, Optional.of(JANVIER.plusDays(1)));

        // Assert
        assertThat(periode).extracting(PeriodeAppartenance::estEnCours, p -> p.couvre(JANVIER)).containsExactly(false, true);
    }

    @Test
    void doitSavoirSiUnePeriodeEstEnCours() {
        // Act
        boolean enCours = PeriodeAppartenance.depuis(JANVIER).estEnCours();

        // Assert
        assertThat(enCours).isTrue();
    }

    @Test
    void doitSavoirSiLaPeriodeCommenceAuPlusTotCeJour() {
        // Arrange
        PeriodeAppartenance periode = PeriodeAppartenance.depuis(JANVIER);

        // Act
        List<Boolean> reponses = Stream.of(JANVIER.minusDays(1), JANVIER, JANVIER.plusDays(1)).map(periode::commenceAuPlusTot).toList();

        // Assert
        assertThat(reponses).containsExactly(true, true, false);
    }

    @Test
    void doitTerminerLaPeriodeCeJour() {
        // Act
        PeriodeAppartenance terminee = PeriodeAppartenance.depuis(JANVIER).termineeLe(JUILLET);

        // Assert
        assertThat(terminee).isEqualTo(new PeriodeAppartenance(JANVIER, Optional.of(JUILLET)));
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueComposante(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> constructionsIncompletes() {
        PeriodeAppartenance periode = PeriodeAppartenance.depuis(JANVIER);
        AppartenanceId id = new AppartenanceId(UUID.randomUUID());
        return Stream.of(
                () -> new PeriodeAppartenance(null, Optional.empty()),
                () -> new PeriodeAppartenance(JANVIER, null),
                () -> new AppartenanceId(null),
                () -> new CibleAppartenance.Partenaire(null),
                () -> new AppartenanceOrganisation(null, LOCATAIRE, CHEFFE, DONNEUR_ORDRE, periode),
                () -> new AppartenanceOrganisation(id, null, CHEFFE, DONNEUR_ORDRE, periode),
                () -> new AppartenanceOrganisation(id, LOCATAIRE, null, DONNEUR_ORDRE, periode),
                () -> new AppartenanceOrganisation(id, LOCATAIRE, CHEFFE, null, periode),
                () -> new AppartenanceOrganisation(id, LOCATAIRE, CHEFFE, DONNEUR_ORDRE, null),
                () -> SuccessionAppartenances.terminer(Optional.empty(), null));
    }

    @Test
    void doitCorrigerLaCibleSansToucherALaPeriode() {
        // Arrange
        AppartenanceOrganisation donneur = appartenance(DONNEUR_ORDRE, JANVIER);

        // Act
        AppartenanceOrganisation corrigee = donneur.corrigee(BOREALE);

        // Assert
        assertThat(corrigee).isEqualTo(new AppartenanceOrganisation(donneur.id(), LOCATAIRE, CHEFFE, BOREALE, donneur.periode()));
    }

    @Test
    void doitTerminerLAppartenanceCeJour() {
        // Arrange
        AppartenanceOrganisation donneur = appartenance(DONNEUR_ORDRE, JANVIER);

        // Act
        AppartenanceOrganisation terminee = donneur.termineeLe(JUILLET);

        // Assert
        assertThat(terminee).isEqualTo(new AppartenanceOrganisation(donneur.id(), LOCATAIRE, CHEFFE, DONNEUR_ORDRE,
                new PeriodeAppartenance(JANVIER, Optional.of(JUILLET))));
    }

    @Test
    void doitOuvrirLaPremierePeriode() {
        // Arrange
        AppartenanceOrganisation demandee = appartenance(DONNEUR_ORDRE, JUILLET);

        // Act
        ChangementAppartenance changement = SuccessionAppartenances.rattacher(Optional.empty(), demandee);

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Ouverture(demandee));
    }

    @Test
    void doitNeRienEcrirePourLaMemeCible() {
        // Arrange
        AppartenanceOrganisation actuelle = appartenance(BOREALE, JANVIER);

        // Act
        ChangementAppartenance changement = SuccessionAppartenances.rattacher(Optional.of(actuelle), appartenance(BOREALE, JUILLET));

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Aucun());
    }

    @Test
    void doitCorrigerUnePeriodeOuverteLeJourMeme() {
        // Arrange
        AppartenanceOrganisation actuelle = appartenance(DONNEUR_ORDRE, JUILLET);

        // Act
        ChangementAppartenance changement = SuccessionAppartenances.rattacher(Optional.of(actuelle), appartenance(BOREALE, JUILLET));

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Correction(actuelle.corrigee(BOREALE)));
    }

    @Test
    void doitTerminerLaPeriodeQuiACouruEtOuvrirLaSuivanteLeMemeJour() {
        // Arrange
        AppartenanceOrganisation actuelle = appartenance(DONNEUR_ORDRE, JANVIER);
        AppartenanceOrganisation demandee = appartenance(BOREALE, JUILLET);

        // Act
        ChangementAppartenance changement = SuccessionAppartenances.rattacher(Optional.of(actuelle), demandee);

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Succession(actuelle.termineeLe(JUILLET), demandee));
    }

    @Test
    void doitRefuserDeRattacherAUnePeriodeDejaTerminee() {
        // Arrange
        AppartenanceOrganisation terminee = appartenance(BOREALE, JANVIER).termineeLe(JUILLET);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> SuccessionAppartenances.rattacher(Optional.empty(), terminee));
    }

    @Test
    void doitNeRienTerminerSansPeriodeEnCours() {
        // Act
        ChangementAppartenance changement = SuccessionAppartenances.terminer(Optional.empty(), JUILLET);

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Aucun());
    }

    @Test
    void doitRetirerUnePeriodeQuiNAPasCouru() {
        // Arrange
        AppartenanceOrganisation actuelle = appartenance(BOREALE, JUILLET);

        // Act
        ChangementAppartenance changement = SuccessionAppartenances.terminer(Optional.of(actuelle), JUILLET);

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Retrait(actuelle));
    }

    @Test
    void doitTerminerUnePeriodeQuiACouru() {
        // Arrange
        AppartenanceOrganisation actuelle = appartenance(BOREALE, JANVIER);

        // Act
        ChangementAppartenance changement = SuccessionAppartenances.terminer(Optional.of(actuelle), JUILLET);

        // Assert
        assertThat(changement).isEqualTo(new ChangementAppartenance.Terminaison(actuelle.termineeLe(JUILLET)));
    }

    @Test
    void doitSignalerUnConflitParSonCode() {
        // Act
        AppartenanceModifieeEntreTemps conflit = new AppartenanceModifieeEntreTemps();

        // Assert
        assertThat(conflit.code()).isEqualTo("identite.appartenance.modifiee");
    }

    private static AppartenanceOrganisation appartenance(CibleAppartenance cible, LocalDate debut) {
        return new AppartenanceOrganisation(new AppartenanceId(UUID.randomUUID()), LOCATAIRE, CHEFFE, cible, PeriodeAppartenance.depuis(debut));
    }
}
