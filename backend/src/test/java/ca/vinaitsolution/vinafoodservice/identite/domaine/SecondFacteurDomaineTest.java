package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Second facteur TOTP (EF-33, ADR 0045) : fenêtre ±1 pas, rejeu refusé, délai progressif, défi borné ; codes saisis et secret. */
class SecondFacteurDomaineTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final UtilisateurId PERSONNE = new UtilisateurId(UUID.randomUUID());
    private static final Instant MAINTENANT = Instant.ofEpochSecond(1_800_012_345L);
    private static final long PAS = SecondFacteur.pas(MAINTENANT);
    /** Code attendu d'un pas : le numéro du pas sur six chiffres (le calcul HMAC est hors du domaine). */
    private static final LongFunction<String> CODES = pas -> String.format("%06d", pas % 1_000_000);

    private static String code(long pas) {
        return CODES.apply(pas);
    }

    private static SecondFacteur actif() {
        SecondFacteur facteur = SecondFacteur.enAttente(TENANT, PERSONNE, new SecretChiffre("chiffre"));
        facteur.activer(code(PAS - 10), MAINTENANT.minus(Duration.ofMinutes(5)), CODES);
        return facteur;
    }

    @ParameterizedTest(name = "décalage {0} pas → {1}")
    @CsvSource({"-1, true", "0, true", "1, true", "-2, false", "2, false"})
    void doitAccepterLePasCourantAUnPasPres(long decalage, boolean attendu) {
        // Arrange
        SecondFacteur facteur = actif();

        // Act
        boolean accepte = facteur.verifier(code(PAS + decalage), MAINTENANT, CODES);

        // Assert
        assertThat(accepte).isEqualTo(attendu);
    }

    @Test
    void doitRefuserLeRejeuDuMemeCode() {
        // Arrange
        SecondFacteur facteur = actif();
        facteur.verifier(code(PAS), MAINTENANT, CODES);

        // Act
        boolean rejoue = facteur.verifier(code(PAS), MAINTENANT.plusSeconds(5), CODES);

        // Assert
        assertThat(rejoue).isFalse();
        assertThat(facteur.etat().dernierPas()).isEqualTo(PAS);
        assertThat(facteur.etat().echecs()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnCodeDUnPasAnterieurAuDernierAccepte() {
        // Arrange
        SecondFacteur facteur = actif();
        facteur.verifier(code(PAS + 1), MAINTENANT, CODES);

        // Act
        boolean ancien = facteur.verifier(code(PAS), MAINTENANT, CODES);

        // Assert
        assertThat(ancien).isFalse();
    }

    @Test
    void doitImposerUnDelaiProgressifAuDelaDeCinqCodesFaux() {
        // Arrange
        SecondFacteur facteur = actif();
        facteur.verifier("000000", MAINTENANT, CODES);
        facteur.verifier("000000", MAINTENANT, CODES);
        facteur.verifier("000000", MAINTENANT, CODES);
        facteur.verifier("000000", MAINTENANT, CODES);

        // Act
        facteur.verifier("000000", MAINTENANT, CODES);

        // Assert
        assertThat(facteur.estEnAttente(MAINTENANT)).isTrue();
        assertThat(facteur.etat().essaiPermisLe()).contains(MAINTENANT.plusSeconds(1));
        assertThat(facteur.verifier(code(PAS), MAINTENANT, CODES)).isFalse();
        assertThat(facteur.estEnAttente(MAINTENANT.plusSeconds(10))).isFalse();
    }

    @Test
    void doitRemettreLesEchecsAZeroApresUnCodeJuste() {
        // Arrange
        SecondFacteur facteur = actif();
        facteur.verifier("000000", MAINTENANT, CODES);

        // Act
        facteur.verifier(code(PAS), MAINTENANT, CODES);

        // Assert
        assertThat(facteur.etat().echecs()).isZero();
        assertThat(facteur.etat().estActif()).isTrue();
    }

    @Test
    void doitActiverAuPremierCodeJusteEtRetenirSonPas() {
        // Arrange
        SecondFacteur facteur = SecondFacteur.enAttente(TENANT, PERSONNE, new SecretChiffre("chiffre"));

        // Act
        boolean active = facteur.activer(code(PAS), MAINTENANT, CODES);

        // Assert
        assertThat(active).isTrue();
        assertThat(facteur.etat()).isEqualTo(new SecondFacteur.Etat(true, PAS, 0, Optional.empty(), Optional.of(MAINTENANT)));
        assertThat(facteur.verifier(code(PAS), MAINTENANT, CODES)).isFalse();
        assertThat(facteur.locataire()).isEqualTo(TENANT);
        assertThat(facteur.utilisateur()).isEqualTo(PERSONNE);
        assertThat(facteur.secret()).isEqualTo(new SecretChiffre("chiffre"));
    }

    @Test
    void doitResterEnAttenteSiLePremierCodeEstFaux() {
        // Arrange
        SecondFacteur facteur = SecondFacteur.enAttente(TENANT, PERSONNE, new SecretChiffre("chiffre"));

        // Act
        boolean active = facteur.activer("999999", MAINTENANT, CODES);

        // Assert
        assertThat(active).isFalse();
        assertThat(facteur.etat().estActif()).isFalse();
    }

    @Test
    void doitCompterLesCodesDeSecours() {
        // Arrange
        SecondFacteur facteur = actif();
        facteur.echouerParCodeDeSecours(MAINTENANT);

        // Act
        facteur.reussirParCodeDeSecours();

        // Assert
        assertThat(facteur.etat().echecs()).isZero();
        assertThat(facteur.etat().estActif()).isTrue();
    }

    @Test
    void doitRefuserDesCompteursNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SecondFacteur.Etat(true, -1, 0, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitRefuserDesEchecsNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SecondFacteur.Etat(true, 0, -1, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitCalculerLePasDeTrenteSecondes() {
        // Act
        long pas = SecondFacteur.pas(Instant.ofEpochSecond(59));

        // Assert
        assertThat(pas).isEqualTo(1);
    }

    @Test
    void doitBornerLeDefiDansLeTempsEtEnEssais() {
        // Arrange
        DefiSecondFacteur defi = DefiSecondFacteur.emettre(TENANT, "e".repeat(64),
                new DefiSecondFacteur.Porteur(PERSONNE, MethodeAuthentification.ANNUAIRE, 3), MAINTENANT);

        // Act
        DefiSecondFacteur epuise = defi.apresUnEssai().apresUnEssai().apresUnEssai().apresUnEssai().apresUnEssai();

        // Assert
        assertThat(defi.estValable(MAINTENANT.plus(Duration.ofMinutes(4)))).isTrue();
        assertThat(defi.estValable(MAINTENANT.plus(DefiSecondFacteur.VALIDITE))).isFalse();
        assertThat(epuise.essais()).isEqualTo(DefiSecondFacteur.ESSAIS_MAXIMUM);
        assertThat(epuise.estValable(MAINTENANT)).isFalse();
        assertThat(defi.expireLe()).isEqualTo(MAINTENANT.plus(DefiSecondFacteur.VALIDITE));
    }

    @ParameterizedTest(name = "essais {0}")
    @ValueSource(ints = {-1, 6})
    void doitRefuserUnNombreDEssaisHorsBornes(int essais) {
        // Arrange
        DefiSecondFacteur.Porteur porteur = new DefiSecondFacteur.Porteur(PERSONNE, MethodeAuthentification.LOCALE, 0);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DefiSecondFacteur(TENANT, "e", porteur, MAINTENANT, essais));
    }

    @ParameterizedTest(name = "« {0} » → TOTP {1}")
    @CsvSource({"123456, true", "' 123 456 ', true", "abcd-efgh-ijkl-mnop, false", "ABCDEFGHIJKLMNOP, false"})
    void doitLireUnCodeTotpOuUnCodeDeSecours(String saisie, boolean estTotp) {
        // Act
        CodeVerification code = new CodeVerification(saisie);

        // Assert
        assertThat(code.estTotp()).isEqualTo(estTotp);
        assertThat(code.reveler()).doesNotContain(" ", "-");
        assertThat(code.toString()).isEqualTo("CodeVerification[***]");
    }

    @ParameterizedTest(name = "« {0} »")
    @NullSource
    @ValueSource(strings = {"12345", "1234567", "ABCDEFGHIJKLMNO1", "abc", "0123456789012345678901234567890123456789012345678901234567890123456"})
    void doitRefuserUnCodeMalForme(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeVerification(saisie))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().champ()).isEqualTo(CodeVerification.CHAMP));
    }

    @Test
    void doitEncoderLeSecretEnBase32SansLeDivulguer() {
        // Arrange
        SecretTotp secret = new SecretTotp("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

        // Act
        String base32 = secret.base32();

        // Assert
        assertThat(base32).isEqualTo("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
        assertThat(secret.cleLisible()).isEqualTo("GEZD GNBV GY3T QOJQ GEZD GNBV GY3T QOJQ");
        assertThat(secret.reveler()).hasSize(SecretTotp.OCTETS);
        assertThat(secret.toString()).isEqualTo("SecretTotp[***]");
    }

    @Test
    void doitExigerUnSecretDeCentSoixanteBits() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SecretTotp(new byte[10]));
    }

    @Test
    void doitExigerUnSecret() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SecretTotp(null));
    }

    @Test
    void doitMasquerLeSecretChiffre() {
        // Act
        SecretChiffre chiffre = new SecretChiffre("abc");

        // Assert
        assertThat(chiffre.toString()).isEqualTo("SecretChiffre[***]");
        assertThatIllegalArgumentException().isThrownBy(() -> new SecretChiffre(" "));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"locale, LOCALE", "annuaire, ANNUAIRE"})
    void doitRetrouverLaMethodeParSonCode(String code, MethodeAuthentification attendue) {
        // Act
        Optional<MethodeAuthentification> methode = MethodeAuthentification.parCode(code);

        // Assert
        assertThat(methode).contains(attendue);
        assertThat(attendue.code()).isEqualTo(code);
        assertThat(MethodeAuthentification.parCode("oidc")).isEmpty();
    }

    @Test
    void doitRefuserUneGenerationNegative() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthentificationSession(MethodeAuthentification.LOCALE, -1, false));
    }

    @Test
    void doitBornerLeDetailDuJournal() {
        // Act
        EvenementAcces evenement = new EvenementAcces(TENANT, EvenementAcces.Nature.ROLES_RETIRES_PAR_ANNUAIRE, Optional.empty(),
                Optional.empty(), Optional.empty(), "x".repeat(600));

        // Assert
        assertThat(evenement.detail()).hasSize(500);
        assertThat(new EvenementAcces(TENANT, EvenementAcces.Nature.DECONNEXION, Optional.empty(), Optional.empty(), Optional.empty(),
                null).detail()).isEmpty();
    }
}
