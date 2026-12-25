package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvenantId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ChangementAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CycleCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EchecsEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LivraisonsRecues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAnnulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.aggregator.ArgumentsAccessor;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs du cycle de vie des commandes (VF-92, ADR 0206) : statut dérivé, motifs, avenant, échecs d'envoi. */
class ValeursCycleCommandeTest {

    private static final Instant LE = Instant.parse("2026-12-06T09:00:00Z");
    private static final DenreeId POULET = new DenreeId(UUID.randomUUID());

    @ParameterizedTest
    @CsvSource({
            "BROUILLON, true, true, false, BROUILLON",
            "A_VALIDER, true, false, true, A_VALIDER",
            "ANNULEE, true, true, true, ANNULEE",
            "ENVOYEE, true, true, true, RECUE",
            "CONFIRMEE, false, false, true, RECUE_PARTIELLEMENT",
            "CONFIRMEE, true, false, false, CONFIRMEE",
            "ENVOYEE, true, false, false, ENVOI_EN_ECHEC",
            "ENVOYEE, false, false, false, ENVOYEE"})
    void doitDeriverLeStatutAffiche(ArgumentsAccessor cas) {
        // Arrange
        LivraisonsRecues livraisons = new LivraisonsRecues(cas.getBoolean(2), cas.getBoolean(3));

        // Act
        StatutCommandeFournisseur statut = StatutCommandeFournisseur.de(cas.get(0, EtatCommandeFournisseur.class), cas.getBoolean(1),
                livraisons);

        // Assert
        assertThat(statut).isEqualTo(cas.get(4, StatutCommandeFournisseur.class));
    }

    @ParameterizedTest
    @CsvSource({"BROUILLON, true, false, true", "A_VALIDER, false, false, true", "ENVOYEE, false, true, true",
            "CONFIRMEE, false, true, true", "ANNULEE, false, false, false"})
    void doitQualifierChaqueEtat(EtatCommandeFournisseur etat, boolean modifiable, boolean envoyee, boolean annulable) {
        // Act
        List<Boolean> qualites = List.of(etat.estModifiable(), etat.estEnvoyee(), etat.estAnnulable());

        // Assert
        assertThat(qualites).containsExactly(modifiable, envoyee, annulable);
    }

    @Test
    void doitRetirerLesBlancsDuMotifDAnnulation() {
        // Act
        MotifAnnulation motif = new MotifAnnulation("  Site fermé ");

        // Assert
        assertThat(motif.valeur()).isEqualTo("Site fermé");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void doitRefuserUnMotifDAnnulationAbsent(String valeur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifAnnulation(valeur))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("motif", MotifAnnulation.INVALIDE)));
    }

    @Test
    void doitRefuserUnMotifDAnnulationTropLong() {
        // Arrange
        String long501 = "a".repeat(MotifAnnulation.MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifAnnulation(long501));
    }

    @Test
    void doitAdmettreUnMotifDAvenantDeCinqCentsCaracteres() {
        // Act
        MotifAvenant motif = new MotifAvenant(" " + "a".repeat(MotifAvenant.MAXIMUM) + " ");

        // Assert
        assertThat(motif.valeur()).hasSize(MotifAvenant.MAXIMUM);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" "})
    void doitRefuserUnMotifDAvenantAbsent(String valeur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifAvenant(valeur))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("motif", MotifAvenant.INVALIDE)));
    }

    @Test
    void doitRefuserUnMotifDAvenantTropLong() {
        // Arrange
        String long501 = "a".repeat(MotifAvenant.MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifAvenant(long501));
    }

    @Test
    void doitRefuserUnChangementQuiNeChangeRien() {
        // Arrange
        QuantiteCommandee deux = new QuantiteCommandee(new BigDecimal("2"));
        QuantiteCommandee deuxAussi = new QuantiteCommandee(new BigDecimal("2.000"));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ChangementAvenant(POULET, deux, deuxAussi));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, Avenant.NUMERO_MAX + 1})
    void doitRefuserUnNumeroDAvenantHorsBornes(int numero) {
        // Arrange
        List<ChangementAvenant> changements = List.of(changement());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> avenant(numero, changements));
    }

    @Test
    void doitRefuserUnAvenantSansChangement() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> avenant(1, List.of()));
    }

    @Test
    void doitAdmettreLeQuatreVingtDixNeuviemeAvenant() {
        // Act
        Avenant avenant = avenant(Avenant.NUMERO_MAX, List.of(changement()));

        // Assert
        assertThat(avenant.numero()).isEqualTo(Avenant.NUMERO_MAX);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Avenant.NUMERO_MAX + 1})
    void doitRefuserUnCycleAuNumeroDAvenantHorsBornes(int numero) {
        // Act & Assert
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CycleCommandeFournisseur(numero, Optional.empty(), Optional.empty(), EchecsEnvoi.AUCUN));
    }

    @Test
    void doitConsignerEtLeverLesEchecsParCanal() {
        // Arrange
        EchecsEnvoi deux = EchecsEnvoi.AUCUN.avec(CanalEnvoi.COURRIEL, LE).avec(CanalEnvoi.API, LE.plusSeconds(1));

        // Act
        EchecsEnvoi sansCourriel = deux.sans(CanalEnvoi.COURRIEL);

        // Assert
        assertThat(deux.canaux()).containsExactlyInAnyOrder(CanalEnvoi.COURRIEL, CanalEnvoi.API);
        assertThat(deux.de(CanalEnvoi.API)).contains(LE.plusSeconds(1));
        assertThat(sansCourriel.canaux()).containsExactly(CanalEnvoi.API);
        assertThat(sansCourriel.sans(CanalEnvoi.API).estVide()).isTrue();
        assertThat(EchecsEnvoi.AUCUN.avec(CanalEnvoi.API, LE).estVide()).isFalse();
    }

    private static ChangementAvenant changement() {
        return new ChangementAvenant(POULET, new QuantiteCommandee(BigDecimal.ONE), new QuantiteCommandee(BigDecimal.TWO));
    }

    private static Avenant avenant(int numero, List<ChangementAvenant> changements) {
        return new Avenant(new AvenantId(UUID.randomUUID()), numero, new MotifAvenant("Ajustement"),
                new Acte(new Acteur("valideur-essai"), LE), changements);
    }
}
