package ca.vinaitsolution.vinafoodservice.synchronisation.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.OperationExpiree;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.OperationFuture;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.SiteSynchronisationIntrouvable;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.politique.PolitiqueFenetreHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.PermissionSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.StatutOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Valeurs et politique du module synchronisation (VF-15, ADR 0102) : durée de vie hors ligne, fenêtre d'admission, clé. */
class ValeursSynchronisationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-06T12:00:00Z");
    private final PolitiqueFenetreHorsLigne fenetre = new PolitiqueFenetreHorsLigne(new DureeHorsLigne(24));

    @ParameterizedTest
    @ValueSource(ints = {0, 721})
    void doitRefuserUneDureeHorsBornes(int heures) {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new DureeHorsLigne(heures));
    }

    @Test
    void doitCalculerLEcheanceDesDonnees() {
        // Act
        Instant echeance = DureeHorsLigne.PAR_DEFAUT.echeance(MAINTENANT);

        // Assert
        assertThat(echeance).isEqualTo(MAINTENANT.plus(Duration.ofHours(72)));
        assertThat(new DureeHorsLigne(DureeHorsLigne.MINIMUM).heures()).isEqualTo(1);
        assertThat(new DureeHorsLigne(DureeHorsLigne.MAXIMUM).heures()).isEqualTo(720);
    }

    @ParameterizedTest
    @ValueSource(longs = {-86_400, 300})
    void doitAdmettreUneSaisieDansLaFenetre(long decalage) {
        // Act
        Throwable refus = catchThrowable(() -> fenetre.verifier(MAINTENANT.plusSeconds(decalage), MAINTENANT));

        // Assert
        assertThat(refus).isNull();
    }

    @Test
    void doitRefuserUneSaisieExpiree() {
        // Act & Assert
        assertThatExceptionOfType(OperationExpiree.class)
                .isThrownBy(() -> fenetre.verifier(MAINTENANT.minus(Duration.ofHours(24)).minusSeconds(1), MAINTENANT))
                .extracting(OperationExpiree::code).isEqualTo("synchronisation.operation.expiree");
    }

    @Test
    void doitRefuserUneSaisieDuFutur() {
        // Act & Assert
        assertThatExceptionOfType(OperationFuture.class)
                .isThrownBy(() -> fenetre.verifier(MAINTENANT.plus(Duration.ofMinutes(5)).plusSeconds(1), MAINTENANT))
                .extracting(OperationFuture::code).isEqualTo("synchronisation.operation.future");
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerSesComposantes(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> constructionsIncompletes() {
        OperationId cle = new OperationId(UUID.randomUUID());
        Acteur chef = new Acteur("chef");
        TypeOperation type = TypeOperation.CONSTAT_RECEPTION;
        return Stream.of(() -> new PolitiqueFenetreHorsLigne(null), () -> new OperationId(null),
                () -> new OperationRecue(null, type, chef, MAINTENANT, MAINTENANT), () -> new OperationRecue(cle, null, chef, MAINTENANT,
                        MAINTENANT), () -> new OperationRecue(cle, type, null, MAINTENANT, MAINTENANT),
                () -> new OperationRecue(cle, type, chef, null, MAINTENANT), () -> new OperationRecue(cle, type, chef, MAINTENANT, null));
    }

    @Test
    void doitNommerSesCodes() {
        // Act
        String permission = PermissionSynchronisation.SYNCHRONISER.code();

        // Assert
        assertThat(permission).isEqualTo("synchronisation.synchroniser");
        assertThat(PermissionSynchronisation.PARAMETRER.code()).isEqualTo("synchronisation.parametrer");
        assertThat(new SiteSynchronisationIntrouvable().code()).isEqualTo("synchronisation.site.introuvable");
        assertThat(StatutOperation.values()).hasSize(4);
        assertThat(TypeOperation.values()).hasSize(7);
    }
}
