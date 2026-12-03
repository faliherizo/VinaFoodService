package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de la limite de débit (API4:2023), exécuté contre la doublure et contre l'adaptateur en mémoire (LSP) : exactement
 * {@value #MAXIMUM_DU_CONTRAT} demandes permises par clé dans la fenêtre, puis un délai positif ; chaque clé compte à part.
 */
public interface LimiteDebitContrat {

    int MAXIMUM_DU_CONTRAT = 3;

    /** Limite réglée sur {@value #MAXIMUM_DU_CONTRAT} demandes par clé, pour toutes les portées. */
    LimiteDebit limite();

    @Test
    default void doitPermettreLeQuotaPuisAnnoncerUnDelaiPositif() {
        // Arrange
        CleDebit cle = new CleDebit(CleDebit.Portee.ORIGINE_IDENTIFIANT, "203.0.113.7/jtremblay");
        limite().consommer(cle);
        limite().consommer(cle);
        limite().consommer(cle);

        // Act
        Optional<Duration> attente = limite().consommer(cle);

        // Assert
        assertThat(attente).get().satisfies(delai -> assertThat(delai).isPositive());
    }

    @Test
    default void doitCompterChaqueCleAPart() {
        // Arrange
        CleDebit cle = new CleDebit(CleDebit.Portee.ORIGINE_IDENTIFIANT, "203.0.113.7/jtremblay");
        limite().consommer(cle);
        limite().consommer(cle);
        limite().consommer(cle);

        // Act
        Optional<Duration> autre = limite().consommer(new CleDebit(CleDebit.Portee.ORIGINE_IDENTIFIANT, "203.0.113.7/msavard"));

        // Assert
        assertThat(autre).isEmpty();
    }
}
