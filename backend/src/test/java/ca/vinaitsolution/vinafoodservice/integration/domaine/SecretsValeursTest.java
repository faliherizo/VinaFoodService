package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretRefuse;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Valeur d'un secret toujours masquée, versions acceptées pendant la rotation, échecs typés du coffre (VF-61, ADR 0188). FICTIFS. */
class SecretsValeursTest {

    private static final ValeurSecrete COURANTE = new ValeurSecrete("secret-courant");
    private static final ValeurSecrete PRECEDENTE = new ValeurSecrete("secret-precedent");

    @Test
    void doitMasquerLaValeurDansToutAffichage() {
        // Act
        String affichage = COURANTE + " " + new VersionsSecret(COURANTE, Optional.of(PRECEDENTE));

        // Assert
        assertThat(affichage).doesNotContain("secret-courant").doesNotContain("secret-precedent").contains("ValeurSecrete[masquée]");
        assertThat(COURANTE.valeur()).isEqualTo("secret-courant");
    }

    @Test
    void doitRefuserUnSecretVide() {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new ValeurSecrete(""));
    }

    @Test
    void doitRefuserUnSecretAbsent() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ValeurSecrete(null));
    }

    @Test
    void doitAccepterLaCouranteEtLaPrecedenteEnVerification() {
        // Arrange
        VersionsSecret versions = new VersionsSecret(COURANTE, Optional.of(PRECEDENTE));

        // Act
        List<ValeurSecrete> acceptees = versions.accepteesEnVerification();

        // Assert
        assertThat(acceptees).containsExactly(COURANTE, PRECEDENTE);
    }

    @Test
    void doitNAccepterQueLaCouranteSansRotation() {
        // Act
        VersionsSecret seule = VersionsSecret.seule(COURANTE);

        // Assert
        assertThat(seule.precedente()).isEmpty();
        assertThat(seule.accepteesEnVerification()).containsExactly(COURANTE);
    }

    @Test
    void doitIgnorerUnePrecedenteIdentiqueALaCourante() {
        // Act
        VersionsSecret versions = new VersionsSecret(COURANTE, Optional.of(new ValeurSecrete("secret-courant")));

        // Assert
        assertThat(versions.precedente()).isEmpty();
        assertThat(versions.accepteesEnVerification()).containsExactly(COURANTE);
    }

    @Test
    void doitExigerLaVersionCourante() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new VersionsSecret(null, Optional.empty()));
    }

    @Test
    void doitExigerLaVersionPrecedenteFacultative() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new VersionsSecret(COURANTE, null));
    }

    @Test
    void doitPorterDesCodesStablesConsignesAuJournal() {
        // Act
        List<EchangeEchoue> echecs = List.of(new SecretIntrouvable(), new CoffreInjoignable(),
                new SecretRefuse(EchangeEchoue.REFUS_FOURNISSEUR));

        // Assert
        assertThat(echecs).extracting(EchangeEchoue::code).containsExactly(EchangeEchoue.SECRET_ABSENT, EchangeEchoue.COFFRE_INJOIGNABLE,
                EchangeEchoue.REFUS_FOURNISSEUR);
    }
}
