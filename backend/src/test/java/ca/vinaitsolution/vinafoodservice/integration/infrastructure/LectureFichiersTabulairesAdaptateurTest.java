package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneFichierVue;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.fichier.adaptateur.LectureFichiersTabulairesAdaptateur;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Port publié du module integration (VF-03) : lignes lues rendues en vues, erreurs par code et colonne, refus du fichier entier. */
class LectureFichiersTabulairesAdaptateurTest {

    private static final List<String> COLONNES = List.of("code_produit", "prix");

    private final LectureFichiersTabulairesAdaptateur adaptateur = new LectureFichiersTabulairesAdaptateur();

    @Test
    void doitPublierChaqueLigneAvecSonErreurEtSaColonne() {
        // Arrange
        byte[] contenu = "code_produit;prix\nDN-1;4,5\nDN-2;=1\n\"DN-3;4\nDN-4".getBytes(StandardCharsets.UTF_8);

        // Act
        List<LigneFichierVue> lignes = adaptateur.lireCsv(contenu, COLONNES);

        // Assert
        assertThat(lignes).containsExactly(new LigneFichierVue(2, List.of("DN-1", "4,5"), Optional.empty(), Optional.empty()),
                new LigneFichierVue(3, List.of("DN-2", "=1"), Optional.of("integration.ligne.formule"), Optional.of("prix")),
                new LigneFichierVue(4, List.of(), Optional.of("integration.ligne.guillemets"), Optional.empty()),
                new LigneFichierVue(5, List.of(), Optional.of("integration.ligne.colonnes"), Optional.empty()));
    }

    @Test
    void doitRefuserLeFichierEntierSurLeChampFichier() {
        // Arrange
        byte[] contenu = "code;prix\nDN-1;4".getBytes(StandardCharsets.UTF_8);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> adaptateur.lireCsv(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.entete"));
    }
}
