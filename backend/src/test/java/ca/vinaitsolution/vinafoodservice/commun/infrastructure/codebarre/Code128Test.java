package ca.vinaitsolution.vinafoodservice.commun.infrastructure.codebarre;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Code 128 jeu B (ISO/IEC 15417) : motifs de 11 modules (arrêt : 13), clé modulo 103, et relecture des barres dessinées par un
 * décodeur indépendant qui ne connaît que la table normalisée.
 */
class Code128Test {

    /** Relit les largeurs comme un lecteur : découpe en symboles de 6 éléments (arrêt : 7), retrouve les valeurs par la table. */
    private static List<Integer> relire(List<Integer> largeurs) {
        List<Integer> valeurs = new ArrayList<>();
        int position = 0;
        while (position < largeurs.size()) {
            int taille = largeurs.size() - position == 7 ? 7 : 6;
            StringBuilder motif = new StringBuilder();
            largeurs.subList(position, position + taille).forEach(motif::append);
            valeurs.add(Code128.MOTIFS.indexOf(motif.toString()));
            position += taille;
        }
        return valeurs;
    }

    /** Clé de contrôle recalculée selon la norme : départ B plus chaque valeur pondérée par son rang, modulo 103. */
    private static int cle(List<Integer> donnees) {
        int somme = Code128.DEPART_B;
        for (int rang = 0; rang < donnees.size(); rang++) {
            somme += donnees.get(rang) * (rang + 1);
        }
        return somme % Code128.MODULO;
    }

    @Test
    void doitCompterOnzeModulesParSymboleEtTreizePourLArret() {
        // Act
        List<Integer> sommes = Code128.MOTIFS.stream().map(motif -> motif.chars().map(chiffre -> chiffre - '0').sum()).toList();

        // Assert
        assertThat(Code128.MOTIFS).hasSize(107).doesNotHaveDuplicates();
        assertThat(sommes.subList(0, 106)).containsOnly(11);
        assertThat(sommes.get(106)).isEqualTo(13);
    }

    @Test
    void doitEncoderDepartBCaracteresCleEtArret() {
        // Act
        List<Integer> symboles = Code128.symboles("PJJ123C");

        // Assert
        assertThat(symboles).containsExactly(104, 48, 42, 42, 17, 18, 19, 35, 55, 106);
    }

    @Test
    void doitSeRelireParUnDecodeurIndependant() {
        // Arrange
        String dossier = "D-0042/V7";

        // Act
        List<Integer> largeurs = Code128.largeurs(dossier);

        // Assert
        List<Integer> relues = relire(largeurs);
        assertThat(relues.getFirst()).isEqualTo(Code128.DEPART_B);
        assertThat(relues.getLast()).isEqualTo(Code128.ARRET);
        List<Integer> donnees = relues.subList(1, relues.size() - 2);
        assertThat(donnees.stream().map(valeur -> String.valueOf((char) (valeur + ' '))).reduce("", String::concat)).isEqualTo(dossier);
        assertThat(relues.get(relues.size() - 2)).isEqualTo(cle(donnees));
        assertThat(largeurs.stream().mapToInt(Integer::intValue).sum()).isEqualTo(11 * (dossier.length() + 2) + 13);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "é", "\t", "A\u0001"})
    void doitRefuserUnTexteHorsDuJeuB(String texte) {
        // Act & Assert
        assertThatThrownBy(() -> Code128.largeurs(texte)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUnTexteTropLong() {
        // Act & Assert
        assertThatThrownBy(() -> Code128.symboles("A".repeat(Code128.LONGUEUR_MAXIMALE + 1))).isInstanceOf(IllegalArgumentException.class);
    }
}
