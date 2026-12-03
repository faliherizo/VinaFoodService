package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Contrat du hachage des mots de passe (ADR 0039), exécuté contre la doublure et contre Argon2id (LSP). */
public interface HachageMotDePasseContrat {

    HachageMotDePasse hachage();

    @Test
    default void doitSalerChaqueEmpreinteSansGarderLeMotDePasse() {
        // Arrange
        MotDePasse motDePasse = new MotDePasse("Hopital-2026");

        // Act
        EmpreinteMotDePasse premiere = hachage().hacher(motDePasse);

        // Assert
        assertThat(hachage().hacher(motDePasse)).isNotEqualTo(premiere);
        assertThat(premiere.valeur()).doesNotContain("Hopital-2026");
    }

    @Test
    default void doitReconnaitreLeSeulBonMotDePasse() {
        // Arrange
        EmpreinteMotDePasse empreinte = hachage().hacher(new MotDePasse("Hopital-2026"));

        // Act
        boolean bon = hachage().verifier(new MotDePasse("Hopital-2026"), empreinte);

        // Assert
        assertThat(bon).isTrue();
        assertThat(hachage().verifier(new MotDePasse("Hopital-2027"), empreinte)).isFalse();
    }

    @Test
    default void doitVerifierFacticementSansErreur() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> hachage().verifierFactice(new MotDePasse("quelconque")));
    }
}
