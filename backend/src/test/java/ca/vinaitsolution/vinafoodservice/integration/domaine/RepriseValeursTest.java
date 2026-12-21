package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.LotRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.RepriseHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.TypeRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs de la reprise des données (VF-29) : type, verdict d'une ligne, contenu déposé, permissions et refus. */
class RepriseValeursTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "d", "Denrees", "denrees!", "1prix", "abcdefghijklmnopqrstuvwxyzabcde"})
    void doitRefuserUnTypeMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new TypeReprise(code))
                .satisfies(refus -> assertThat(refus.erreurs()).singleElement()
                        .satisfies(erreur -> assertThat(erreur.code()).isEqualTo("integration.reprise.type-inconnu")));
    }

    @Test
    void doitAdmettreUnTypeEnMinusculesEtTirets() {
        // Act
        TypeReprise type = new TypeReprise("inventaire-ouverture");

        // Assert
        assertThat(type.code()).isEqualTo("inventaire-ouverture");
    }

    @Test
    void doitTronquerUneCleTropLongue() {
        // Act
        VerdictLigne verdict = new VerdictLigne(2, StatutLigneReprise.INCHANGEE, "x".repeat(200), List.of());

        // Assert
        assertThat(verdict.cle()).hasSize(VerdictLigne.CLE_MAX);
    }

    @Test
    void doitRefuserUneLigneAvantLaPremiereLigneDeDonnees() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> RepriseFabrique.aAppliquer(1, "A"));
    }

    @Test
    void doitRefuserUneLigneRejeteeSansErreur() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VerdictLigne(2, StatutLigneReprise.REJETEE, "A", List.of()));
    }

    @Test
    void doitRefuserUneErreurSurUneLigneNonRejetee() {
        // Arrange
        List<ErreurLecture> erreurs = List.of(new ErreurLecture(Optional.empty(), "x"));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VerdictLigne(2, StatutLigneReprise.A_APPLIQUER, "A", erreurs));
    }

    @Test
    void doitProtegerLeContenuDeposeContreToutChangementExterieur() {
        // Arrange
        byte[] fichier = "a;b".getBytes(StandardCharsets.UTF_8);
        ContenuLot contenu = new ContenuLot(RepriseFabrique.DENREES, true, Optional.empty(), fichier);
        fichier[0] = 'z';

        // Act
        contenu.fichier()[1] = 'z';

        // Assert
        assertThat(contenu.fichier()).isEqualTo("a;b".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void doitComparerDeuxContenusParLeursOctets() {
        // Arrange
        ContenuLot contenu = new ContenuLot(RepriseFabrique.DENREES, true, Optional.empty(), RepriseFabrique.FICHIER);

        // Act
        ContenuLot meme = new ContenuLot(RepriseFabrique.DENREES, true, Optional.empty(), RepriseFabrique.FICHIER.clone());

        // Assert
        assertThat(meme).isEqualTo(contenu).hasSameHashCodeAs(contenu)
                .isNotEqualTo(new ContenuLot(RepriseFabrique.DENREES, false, Optional.empty(), RepriseFabrique.FICHIER))
                .isNotEqualTo(new ContenuLot(new TypeReprise("prix"), true, Optional.empty(), RepriseFabrique.FICHIER))
                .isNotEqualTo(new ContenuLot(RepriseFabrique.DENREES, true, Optional.of(LocalDate.EPOCH), RepriseFabrique.FICHIER))
                .isNotEqualTo(new ContenuLot(RepriseFabrique.DENREES, true, Optional.empty(), new byte[] {1}))
                .isNotEqualTo("autre");
        assertThat(contenu.toString()).isEqualTo("ContenuLot[denrees, " + RepriseFabrique.FICHIER.length + " octets]");
    }

    @Test
    void doitNommerChaquePermissionEtChaqueRefus() {
        // Act
        List<String> codes = List.of(PermissionIntegration.LIRE.code(), PermissionIntegration.REPRENDRE.code(),
                new LotRepriseIntrouvable().code(), new RepriseHorsPortee().code(), new TypeRepriseIntrouvable().code());

        // Assert
        assertThat(codes).containsExactly("integration.lire", "integration.reprendre", LotRepriseIntrouvable.CODE,
                RepriseHorsPortee.CODE, TypeRepriseIntrouvable.CODE);
    }
}
