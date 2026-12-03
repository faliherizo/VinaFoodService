package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du générateur de jetons de réinitialisation, exécuté contre la doublure et contre l'adaptateur SHA-256 (LSP). */
public interface GenerateurJetonReinitialisationContrat {

    GenerateurJetonReinitialisation generateur();

    @Test
    default void doitProduireDesJetonsDistincts() {
        // Act
        JetonReinitialisation premier = generateur().nouveau();

        // Assert
        assertThat(generateur().nouveau().reveler()).isNotEqualTo(premier.reveler());
    }

    @Test
    default void doitRendreUneEmpreinteStableQuiNeContientPasLeJeton() {
        // Arrange
        JetonReinitialisation jeton = generateur().nouveau();

        // Act
        String empreinte = generateur().empreinte(jeton);

        // Assert
        assertThat(generateur().empreinte(new JetonReinitialisation(jeton.reveler()))).isEqualTo(empreinte);
        assertThat(empreinte).doesNotContain(jeton.reveler()).isNotEqualTo(generateur().empreinte(generateur().nouveau()));
    }
}
