package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Contrat des ports cryptographiques du second facteur (ADR 0045), exécuté contre la doublure et contre les adaptateurs réels (LSP) :
 * secret relu pour son seul tenant et son seul compte, code de six chiffres propre au pas, codes de secours distincts et empreinte
 * stable, matrice QR rectangulaire non vide.
 */
public interface SecondFacteurCryptographieContrat {

    LocataireId TENANT = new LocataireId(UUID.randomUUID());
    UtilisateurId PERSONNE = new UtilisateurId(UUID.randomUUID());

    ChiffrementSecondFacteur chiffrement();

    CalculTotp totp();

    GenerateurSecondFacteur generateur();

    GenerateurCodeQr qr();

    @Test
    default void doitRelireLeSecretChiffrePourSonTenantEtSonCompte() {
        // Arrange
        SecretTotp secret = generateur().secret();
        SecretChiffre chiffre = chiffrement().chiffrer(TENANT, PERSONNE, secret);

        // Act
        SecretTotp relu = chiffrement().dechiffrer(TENANT, PERSONNE, chiffre);

        // Assert
        assertThat(relu.reveler()).isEqualTo(secret.reveler());
        assertThat(chiffre.encode()).doesNotContain(secret.base32());
    }

    @Test
    default void doitRefuserLeSecretDUnAutreTenant() {
        // Arrange
        SecretChiffre chiffre = chiffrement().chiffrer(TENANT, PERSONNE, generateur().secret());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement().dechiffrer(new LocataireId(UUID.randomUUID()), PERSONNE, chiffre));
    }

    @Test
    default void doitRefuserLeSecretDUnAutreCompte() {
        // Arrange
        SecretChiffre chiffre = chiffrement().chiffrer(TENANT, PERSONNE, generateur().secret());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement().dechiffrer(TENANT, new UtilisateurId(UUID.randomUUID()), chiffre));
    }

    @Test
    default void doitCalculerUnCodeDeSixChiffresPropreAuPas() {
        // Arrange
        SecretTotp secret = generateur().secret();

        // Act
        String code = totp().code(secret, 60_000_411L);

        // Assert
        assertThat(code).matches("\\d{6}").isEqualTo(totp().code(secret, 60_000_411L)).isNotEqualTo(totp().code(secret, 60_000_412L));
    }

    @Test
    default void doitProduireDesCodesDeSecoursDistinctsEtUneEmpreinteStable() {
        // Act
        List<String> codes = generateur().codesSecours(10);

        // Assert
        assertThat(codes).hasSize(10).doesNotHaveDuplicates().allMatch(code -> code.matches("[A-Z2-7]{16}"));
        assertThat(generateur().empreinte(codes.getFirst())).isEqualTo(generateur().empreinte(codes.getFirst()))
                .isNotEqualTo(generateur().empreinte(codes.get(1))).doesNotContain(codes.getFirst().substring(4));
    }

    @Test
    default void doitProduireUneMatriceDeQr() {
        // Act
        List<String> matrice = qr().matrice("otpauth://totp/VinaFoodService:jtremblay?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&issuer=VinaFoodService");

        // Assert
        assertThat(matrice).isNotEmpty().allMatch(rangee -> rangee.matches("[01]+"));
    }
}
