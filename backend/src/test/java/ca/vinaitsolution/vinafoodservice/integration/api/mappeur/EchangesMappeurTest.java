package ca.vinaitsolution.vinafoodservice.integration.api.mappeur;

import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Frontière HTTP des échanges : filtre d'état facultatif et textes facultatifs normalisés. */
class EchangesMappeurTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void doitIgnorerUnFiltreDEtatAbsent(String etat) {
        // Act
        Optional<EtatEnvoi> filtre = EchangesMappeur.etat(etat);

        // Assert
        assertThat(filtre).isEmpty();
    }

    @Test
    void doitLireUnEtatConnu() {
        // Act
        Optional<EtatEnvoi> filtre = EchangesMappeur.etat("ABANDONNE");

        // Assert
        assertThat(filtre).contains(EtatEnvoi.ABANDONNE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void doitTenirPourAbsentUnTexteVide(String valeur) {
        // Act
        Optional<String> texte = EchangesMappeur.texte(valeur);

        // Assert
        assertThat(texte).isEmpty();
    }

    @Test
    void doitRognerUnTexteFourni() {
        // Act
        Optional<String> texte = EchangesMappeur.texte("  fournisseur-essai ");

        // Assert
        assertThat(texte).contains("fournisseur-essai");
    }
}
