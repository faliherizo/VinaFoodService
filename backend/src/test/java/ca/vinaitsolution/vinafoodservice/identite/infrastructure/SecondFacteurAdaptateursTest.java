package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.SecondFacteurCryptographieContrat;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurSecondFacteurAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.CalculTotpAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.ChiffrementSecondFacteurAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.qr.adaptateur.GenerateurCodeQrAdaptateur;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** VM-06 : TOTP RFC 6238, AES-256-GCM par tenant, aléatoire et clé maîtresse du second facteur ; contrat contre les adaptateurs. */
class SecondFacteurAdaptateursTest {

    private static final byte[] CLE = "cle-de-test-du-second-facteur-32".getBytes(StandardCharsets.US_ASCII);
    private static final SecretTotp RFC_6238 = new SecretTotp("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Nested
    class Contrat implements SecondFacteurCryptographieContrat {

        private final ChiffrementSecondFacteurAdaptateur chiffrement = new ChiffrementSecondFacteurAdaptateur(CLE);
        private final GenerateurSecondFacteurAdaptateur generateur =
                new GenerateurSecondFacteurAdaptateur(GenerateurSecondFacteurAdaptateur.SHA_256);

        @Override
        public ChiffrementSecondFacteur chiffrement() {
            return chiffrement;
        }

        @Override
        public CalculTotp totp() {
            return new CalculTotpAdaptateur(CalculTotpAdaptateur.HMAC_SHA1);
        }

        @Override
        public GenerateurSecondFacteur generateur() {
            return generateur;
        }

        @Override
        public GenerateurCodeQr qr() {
            return new GenerateurCodeQrAdaptateur();
        }
    }

    @ParameterizedTest(name = "T = {0} s → {1}")
    @CsvSource({"59, 287082", "1111111109, 081804", "1111111111, 050471", "1234567890, 005924", "2000000000, 279037",
            "20000000000, 353130"})
    void doitRetrouverLesVecteursDeLaRfc6238(long secondes, String attendu) {
        // Act
        String code = new CalculTotpAdaptateur(CalculTotpAdaptateur.HMAC_SHA1).code(RFC_6238, secondes / 30);

        // Assert
        assertThat(code).isEqualTo(attendu);
    }

    @Test
    void doitSignalerUnAlgorithmeHmacIndisponible() {
        // Arrange
        CalculTotpAdaptateur inconnu = new CalculTotpAdaptateur("HmacInconnu");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.code(RFC_6238, 1));
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteIndisponible() {
        // Arrange
        GenerateurSecondFacteurAdaptateur inconnu = new GenerateurSecondFacteurAdaptateur("SHA-inconnu");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.empreinte("AAAAAAAAAAAAAAAA"));
    }

    @Test
    void doitEmpreindreLesCodesDeSecoursEnSha256() {
        // Act
        String empreinte = new GenerateurSecondFacteurAdaptateur(GenerateurSecondFacteurAdaptateur.SHA_256).empreinte("abc");

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void doitChiffrerAvecUnVecteurNeufAChaqueFois() {
        // Arrange
        ChiffrementSecondFacteurAdaptateur chiffrement = new ChiffrementSecondFacteurAdaptateur(CLE);
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        UtilisateurId personne = new UtilisateurId(UUID.randomUUID());

        // Act
        SecretChiffre premier = chiffrement.chiffrer(tenant, personne, RFC_6238);

        // Assert
        assertThat(premier).isNotEqualTo(chiffrement.chiffrer(tenant, personne, RFC_6238));
        assertThat(Base64.getDecoder().decode(premier.encode())).hasSize(12 + 20 + 16);
    }

    @Test
    void doitRefuserUnSecretChiffreTropCourt() {
        // Arrange
        ChiffrementSecondFacteurAdaptateur chiffrement = new ChiffrementSecondFacteurAdaptateur(CLE);
        SecretChiffre tronque = new SecretChiffre(Base64.getEncoder().encodeToString(new byte[8]));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement.dechiffrer(new LocataireId(UUID.randomUUID()),
                new UtilisateurId(UUID.randomUUID()), tronque));
    }

    @Test
    void doitRefuserUneCleMaitresseDeMauvaiseTaille() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ChiffrementSecondFacteurAdaptateur(new byte[16]));
    }

    @Test
    void doitRefuserUneCleMaitresseAbsente() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ChiffrementSecondFacteurAdaptateur(null));
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"", "dHJvcC1jb3VydGU="})
    void doitRefuserLaCleMaitresseDuCoffreMalFormee(String cle) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesSecondFacteur(cle));
    }

    @Test
    void doitLireLaCleMaitresseDuCoffreSansLaDivulguer() {
        // Arrange
        String cle = Base64.getEncoder().encodeToString(CLE);

        // Act
        ProprietesSecondFacteur proprietes = new ProprietesSecondFacteur(cle);

        // Assert
        assertThat(proprietes.octets()).isEqualTo(CLE);
        assertThat(proprietes.toString()).doesNotContain(cle);
    }

    @Test
    void doitRefuserUneCleMaitresseNulle() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesSecondFacteur(null));
    }
}
