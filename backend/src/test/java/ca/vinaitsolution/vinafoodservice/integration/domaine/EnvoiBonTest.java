package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiNonRelancable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.aggregator.ArgumentsAccessor;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Boîte d'envoi des bons (EF-37, ADR 0157) : essai immédiat, reprises à délai croissant et borné, abandon, relance. */
class EnvoiBonTest {

    private static final PolitiqueResilience POLITIQUE = PolitiqueResilience.PAR_DEFAUT;

    private static EnvoiBon programme() {
        return EchangesFabrique.envoi(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID());
    }

    @Test
    void doitProgrammerUnPremierEssaiImmediat() {
        // Act
        EnvoiBon envoi = programme();

        // Assert
        assertThat(List.of(envoi.estDu(EchangesFabrique.LE), envoi.estDu(EchangesFabrique.LE.minusSeconds(1))))
                .containsExactly(true, false);
    }

    @Test
    void doitAccuserUnEnvoiReussi() {
        // Arrange
        Instant le = EchangesFabrique.LE.plusSeconds(5);

        // Act
        EnvoiBon envoye = programme().reussir(le);

        // Assert
        assertThat(envoye.suivi()).isEqualTo(new EnvoiBon.Suivi(EtatEnvoi.ENVOYE, 1, Optional.empty(), Optional.empty(),
                EchangesFabrique.LE, Optional.of(le)));
    }

    @Test
    void doitNePlusEtreDuUneFoisEnvoye() {
        // Arrange
        EnvoiBon envoye = programme().reussir(EchangesFabrique.LE);

        // Act
        boolean du = envoye.estDu(EchangesFabrique.LE.plusSeconds(3600));

        // Assert
        assertThat(du).isFalse();
    }

    @Test
    void doitReprendreApresUnEchecSelonLaPolitique() {
        // Act
        EnvoiBon echoue = programme().echouer("integration.echanges.reseau", EchangesFabrique.LE, POLITIQUE);

        // Assert
        assertThat(echoue.suivi()).isEqualTo(new EnvoiBon.Suivi(EtatEnvoi.EN_ATTENTE, 1, Optional.of(EchangesFabrique.LE.plusSeconds(60)),
                Optional.of("integration.echanges.reseau"), EchangesFabrique.LE, Optional.empty()));
    }

    @Test
    void doitAbandonnerQuandLesEssaisSontEpuises() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.echoue(programme(), POLITIQUE.essaisMaximum() - 1);

        // Act
        EnvoiBon abandonne = envoi.echouer("integration.echanges.delai-depasse", EchangesFabrique.LE, POLITIQUE);

        // Assert
        assertThat(List.of(abandonne.suivi().etat(), abandonne.suivi().essais(), abandonne.suivi().prochainEssai()))
                .containsExactly(EtatEnvoi.ABANDONNE, POLITIQUE.essaisMaximum(), Optional.empty());
    }

    @Test
    void doitRetirerUnEnvoiEnAttenteSansPlusLeRendreDu() {
        // Act
        Optional<EnvoiBon> retire = programme().retirer();

        // Assert
        assertThat(retire).hasValueSatisfying(envoi -> {
            assertThat(envoi.suivi()).isEqualTo(new EnvoiBon.Suivi(EtatEnvoi.RETIRE, 0, Optional.empty(), Optional.empty(),
                    EchangesFabrique.LE, Optional.empty()));
            assertThat(envoi.estDu(EchangesFabrique.LE)).isFalse();
            assertThat(envoi.estAbandonne()).isFalse();
        });
    }

    @Test
    void doitRetirerUnEnvoiAbandonne() {
        // Arrange
        EnvoiBon abandonne = EchangesFabrique.echoue(programme(), POLITIQUE.essaisMaximum());

        // Act
        Optional<EnvoiBon> retire = abandonne.retirer();

        // Assert
        assertThat(retire.map(envoi -> envoi.suivi().etat())).contains(EtatEnvoi.RETIRE);
    }

    @Test
    void doitNeRetirerNiUnEnvoiAccuseNiUnEnvoiDejaRetire() {
        // Arrange
        EnvoiBon accuse = programme().reussir(EchangesFabrique.LE);
        EnvoiBon retire = programme().retirer().orElseThrow();

        // Act
        List<Optional<EnvoiBon>> retraits = List.of(accuse.retirer(), retire.retirer());

        // Assert
        assertThat(retraits).containsExactly(Optional.empty(), Optional.empty());
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiRetire() {
        // Arrange
        EnvoiBon retire = programme().retirer().orElseThrow();

        // Act & Assert
        assertThatExceptionOfType(EnvoiNonRelancable.class).isThrownBy(() -> retire.relancer(EchangesFabrique.LE));
    }

    @Test
    void doitDiffererSansCompterDEssai() {
        // Arrange
        Instant jusqua = EchangesFabrique.LE.plusSeconds(900);

        // Act
        EnvoiBon differe = programme().differer(jusqua);

        // Assert
        assertThat(List.of(differe.suivi().essais(), differe.suivi().prochainEssai(), differe.estDu(EchangesFabrique.LE)))
                .containsExactly(0, Optional.of(jusqua), false);
    }

    @Test
    void doitRelancerUnEnvoiAbandonnePourUnNouveauCycle() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.echoue(programme(), POLITIQUE.essaisMaximum());
        Instant le = EchangesFabrique.LE.plusSeconds(7200);

        // Act
        EnvoiBon relance = envoi.relancer(le);

        // Assert
        assertThat(relance.suivi()).isEqualTo(new EnvoiBon.Suivi(EtatEnvoi.EN_ATTENTE, 0, Optional.of(le),
                Optional.of("integration.echanges.reseau"), EchangesFabrique.LE, Optional.empty()));
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiQuiNEstPasAbandonne() {
        // Arrange
        EnvoiBon envoi = programme();

        // Act & Assert
        assertThatExceptionOfType(EnvoiNonRelancable.class).isThrownBy(() -> envoi.relancer(EchangesFabrique.LE));
    }

    @Test
    void doitRefuserDesEssaisNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EnvoiBon.Suivi(EtatEnvoi.EN_ATTENTE, -1, Optional.empty(),
                Optional.empty(), EchangesFabrique.LE, Optional.empty()));
    }

    @Test
    void doitDoublerLeDelaiJusquAuPlafond() {
        // Arrange
        PolitiqueResilience politique = new PolitiqueResilience(Duration.ofMinutes(1), Duration.ofMinutes(5), 10, 3,
                Duration.ofMinutes(15));

        // Act
        List<Duration> delais = IntStream.rangeClosed(0, 5).mapToObj(essais -> Duration.between(EchangesFabrique.LE,
                politique.prochainEssai(essais, EchangesFabrique.LE).orElseThrow())).toList();

        // Assert
        assertThat(delais).containsExactly(Duration.ofMinutes(1), Duration.ofMinutes(1), Duration.ofMinutes(2), Duration.ofMinutes(4),
                Duration.ofMinutes(5), Duration.ofMinutes(5));
    }

    @ParameterizedTest
    @CsvSource({"0, 30, 6, 3, 15", "2, 1, 6, 3, 15", "1, 30, 0, 3, 15", "1, 30, 21, 3, 15", "1, 30, 6, 0, 15", "1, 30, 6, 3, -1",
            "-1, 30, 6, 3, 15"})
    void doitRefuserUnePolitiqueIncoherente(ArgumentsAccessor politique) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PolitiqueResilience(Duration.ofMinutes(politique.getLong(0)),
                Duration.ofMinutes(politique.getLong(1)), politique.getInteger(2), politique.getInteger(3),
                Duration.ofMinutes(politique.getLong(4))));
    }

    @ParameterizedTest
    @CsvSource({"0, C-2026-0042", "3, C-2026-0042-A3"})
    void doitDonnerLaCleDIdempotenceDuBonEtDeSonAvenant(int avenant, String cle) {
        // Arrange
        EnvoiBon.Destination destination = new EnvoiBon.Destination(EchangesFabrique.fournisseur(), UUID.randomUUID(), "C-2026-0042",
                "{}", avenant);

        // Act
        String idempotence = destination.cleIdempotence();

        // Assert
        assertThat(idempotence).isEqualTo(cle);
    }

    @Test
    void doitProgrammerLeBonDOrigineSansAvenant() {
        // Act
        EnvoiBon envoi = programme();

        // Assert
        assertThat(envoi.destination().avenant()).isZero();
    }

    @Test
    void doitRefuserUnAvenantNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EnvoiBon.Destination(EchangesFabrique.fournisseur(), UUID.randomUUID(),
                "C-2026-0042", "{}", -1));
    }

    @Test
    void doitReconnaitreUnEnvoiAbandonne() {
        // Arrange
        EnvoiBon abandonne = EchangesFabrique.echoue(programme(), POLITIQUE.essaisMaximum());

        // Act
        List<Boolean> etats = List.of(abandonne.estAbandonne(), programme().estAbandonne());

        // Assert
        assertThat(etats).containsExactly(true, false);
    }

    @Test
    void doitRefuserUneReferenceDeBonAAvenantNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ReferenceBon(UUID.randomUUID(), -1));
    }

    @Test
    void doitReferencerUnBonParCommandeEtAvenant() {
        // Arrange
        UUID commande = UUID.randomUUID();

        // Act
        ReferenceBon bon = new ReferenceBon(commande, 2);

        // Assert
        assertThat(bon).isEqualTo(new ReferenceBon(commande, 2));
    }
}
