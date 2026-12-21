package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat d'un coffre distant (VF-61, ADR 0188) : en plus du contrat commun, un coffre qui refuse l'accès est injoignable, typé. */
public interface CoffreSecretsDistantContrat extends CoffreSecretsContrat {

    /** Coffre qui refuse l'accès. */
    CoffreSecrets coffreInjoignable();

    @Test
    default void doitSignalerUnCoffreInjoignable() {
        // Arrange
        CoffreSecrets injoignable = coffreInjoignable();

        // Act & Assert
        assertThatExceptionOfType(CoffreInjoignable.class).isThrownBy(() -> injoignable.lire(TENANT, new ReferenceSecret("seul")));
    }
}
