package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.horloge.adaptateur.HorlogeSystemeAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesSessionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.jeton.adaptateur.EmetteurSessionLocaleAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.ChaineDecodageEssai;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.PlainJWT;
import java.net.URI;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Session locale (ADR 0039) : émise RS256 par identite, vérifiée par la chaîne commune, révoquée par la génération du compte. */
class SessionLocaleJetonTest {

    private static final CleSessionLocale CLE = ChaineDecodageEssai.CLE;
    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final Instant AUTHENTIFIE_LE = Instant.parse("2026-11-27T07:00:00Z");

    private static Horloge horloge(Instant instant) {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return instant;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.ofInstant(instant, ZoneOffset.UTC);
            }
        };
    }

    private static PeriodeSession periode(Instant authentifieLe) {
        return new PeriodeSession(Duration.ofHours(8), authentifieLe, Optional.empty());
    }

    private static DecodeurSessionLocale decodeur(int generationEnVigueur) {
        return decodeur(generationEnVigueur, new HorlogeSystemeAdaptateur(java.time.Clock.systemUTC()));
    }

    private static DecodeurSessionLocale decodeur(int generationEnVigueur, Horloge horloge) {
        return new DecodeurSessionLocale(CLE, (tenant, sujet, methode, generation) -> tenant.equals(TENANT) && "jtremblay".equals(sujet) && "locale".equals(methode)
                && generation == generationEnVigueur, horloge);
    }

    /** Jeton valide authentifié à {@link #AUTHENTIFIE_LE}, d'une échéance lointaine : seule la durée absolue peut le refuser. */
    private static String jetonAuthentifieAuMatin() throws JOSEException {
        SignedJWT jeton = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), new JWTClaimsSet.Builder().issuer(CLE.emetteur())
                .audience(CLE.audience()).subject("jtremblay").claim("locataire", TENANT.valeur().toString()).claim("generation", 3)
                .claim("auth_time", AUTHENTIFIE_LE.getEpochSecond()).issueTime(Date.from(AUTHENTIFIE_LE))
                .expirationTime(Date.from(AUTHENTIFIE_LE.plus(Duration.ofDays(1)))).build());
        jeton.sign(new RSASSASigner(CLE.paire().getPrivate()));
        return jeton.serialize();
    }

    private static AuthentificationSession locale(int generation) {
        return new AuthentificationSession(MethodeAuthentification.LOCALE, generation, false);
    }

    private static String jeton(int generation) {
        return new EmetteurSessionLocaleAdaptateur(CLE, horloge(Instant.now())).emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(generation),
                periode(Instant.now()))
                .jeton();
    }

    private static String forger(JWTClaimsSet.Builder revendications) throws JOSEException {
        SignedJWT jeton = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), revendications.issuer(CLE.emetteur()).audience(CLE.audience())
                .expirationTime(Date.from(Instant.now().plus(Duration.ofMinutes(5)))).build());
        jeton.sign(new RSASSASigner(CLE.paire().getPrivate()));
        return jeton.serialize();
    }

    @Test
    void doitAccepterUneSessionDeLaGenerationEnVigueurSansAucunePermission() {
        // Act
        Jwt decode = decodeur(3).decode(jeton(3));

        // Assert
        assertThat(decode.getSubject()).isEqualTo("jtremblay");
        assertThat(decode.getClaimAsString("locataire")).isEqualTo(TENANT.valeur().toString());
        assertThat(decode.getClaimAsString("iss")).isEqualTo("urn:vinafood:session-locale");
        assertThat(decode.getClaims()).doesNotContainKeys("permissions", "portee");
    }

    @Test
    void doitRefuserUneSessionDUneGenerationPerimee() {
        // Arrange
        String ancienne = jeton(2);

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(ancienne));
    }

    @Test
    void doitRefuserUneSessionExpiree() {
        // Arrange
        String expire = new EmetteurSessionLocaleAdaptateur(CLE, horloge(Instant.now().minus(Duration.ofHours(9))))
                .emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(3), periode(Instant.now())).jeton();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(expire));
    }

    @Test
    void doitRefuserUneSessionSigneeParUneAutreCle() {
        // Arrange
        String etranger = new EmetteurSessionLocaleAdaptateur(CleSessionLocale.depuis(new ProprietesSessionLocale(null, null, null, null)),
                horloge(Instant.now())).emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(3), periode(Instant.now())).jeton();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(etranger));
    }

    @ParameterizedTest
    @ValueSource(strings = {"portee", "permissions", "vinafood_sujet_externe"})
    void doitRefuserUneRevendicationEtrangereAUneSessionLocale(String revendication) throws JOSEException {
        // Arrange
        String forge = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", TENANT.valeur().toString())
                .claim("generation", 3).claim(revendication, List.of("x")).claim("auth_time", Instant.now().getEpochSecond()));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur(3).decode(forge));
    }

    @Test
    void doitRefuserUneSessionSansGeneration() throws JOSEException {
        // Arrange
        String forge = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", TENANT.valeur().toString()));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(forge));
    }

    @Test
    void doitRefuserUneSessionAuTenantIllisible() throws JOSEException {
        // Arrange
        String forge = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", "pas-un-uuid").claim("generation", 3)
                .claim("auth_time", Instant.now().getEpochSecond()));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(forge));
    }

    @Test
    void doitLireUneClePriveeFournieAuFormatPem() {
        // Arrange
        String pem = "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder().encodeToString(CLE.paire().getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";

        // Act
        CleSessionLocale lue = CleSessionLocale.depuis(new ProprietesSessionLocale("urn:vinafood:essai", "api-essai", Duration.ofHours(1), pem));

        // Assert
        assertThat(lue.clePublique()).isEqualTo(CLE.clePublique());
        assertThat(lue.emetteur()).isEqualTo("urn:vinafood:essai");
        assertThat(lue.audience()).isEqualTo("api-essai");
        assertThat(lue.duree()).isEqualTo(Duration.ofHours(1));
        assertThat(lue.toString()).doesNotContain(pem.substring(40, 80));
    }

    @Test
    void doitRefuserDeDemarrerAvecUneClePriveeIllisible() {
        // Arrange
        ProprietesSessionLocale proprietes = new ProprietesSessionLocale(null, null, null, "-----BEGIN PRIVATE KEY-----\nAAAA\n");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> CleSessionLocale.depuis(proprietes));
    }

    @Test
    void doitMasquerLaClePriveeDesProprietes() {
        // Act
        String texte = new ProprietesSessionLocale(" ", "", null, "secret-pem").toString();

        // Assert
        assertThat(texte).doesNotContain("secret-pem").contains("urn:vinafood:session-locale", "vinafood-api", "PT8H");
    }

    @Test
    void doitAiguillerLaSessionLocaleAvantLesAutresDecodeursPuisExigerUnTenantActif() {
        // Arrange
        ChaineDecodage chaine = new ChaineDecodage(new ca.vinaitsolution.vinafoodservice.support.RegistreLocatairesFixe(java.util.Set.of(TENANT)),
                decodeur(3));

        // Act
        Jwt decode = chaine.completer(jeton -> {
            throw new BadJwtException("autre décodeur");
        }).decode(jeton(3));

        // Assert
        assertThat(decode.getSubject()).isEqualTo("jtremblay");
    }

    private static JWTClaimsSet revendicationsValides() {
        return new JWTClaimsSet.Builder().issuer(CLE.emetteur()).audience(CLE.audience()).subject("jtremblay")
                .claim("locataire", TENANT.valeur().toString()).claim("generation", 3).claim("auth_time", Instant.now().getEpochSecond())
                .expirationTime(Date.from(Instant.now().plus(Duration.ofMinutes(5)))).build();
    }

    @Test
    void doitRefuserUnJetonNonSigneAlgNone() {
        // Arrange
        String nonSigne = new PlainJWT(revendicationsValides()).serialize();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(nonSigne));
    }

    @Test
    void doitRefuserUnJetonHs256SigneAvecLaClePubliqueCommeSecret() throws JOSEException {
        // Arrange
        SignedJWT confusion = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), revendicationsValides());
        confusion.sign(new MACSigner(CLE.clePublique().getEncoded()));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(confusion.serialize()));
    }

    @Test
    void doitIgnorerLaCleQueLeJetonAnnonceDansSonEnTeteJwkOuJku() throws JOSEException {
        // Arrange
        KeyPair attaquant = CleSessionLocale.depuis(new ProprietesSessionLocale(null, null, null, null)).paire();
        JWSHeader entete = new JWSHeader.Builder(JWSAlgorithm.RS256).jwk(new RSAKey.Builder((RSAPublicKey) attaquant.getPublic()).build())
                .jwkURL(URI.create("https://attaquant.invalid/jwks.json")).build();
        SignedJWT forge = new SignedJWT(entete, revendicationsValides());
        forge.sign(new RSASSASigner(attaquant.getPrivate()));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(forge.serialize()));
    }

    @Test
    void doitRefuserUneCleRsaDeMoinsDe2048Bits() throws GeneralSecurityException {
        // Arrange
        KeyPairGenerator generateur = KeyPairGenerator.getInstance("RSA");
        generateur.initialize(1024);
        String pem = Base64.getEncoder().encodeToString(generateur.generateKeyPair().getPrivate().getEncoded());
        ProprietesSessionLocale proprietes = new ProprietesSessionLocale(null, null, null, pem);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> CleSessionLocale.depuis(proprietes));
    }

    @Test
    void doitReserverLEmetteurDesSessionsLocalesAUnUrnDeLaPlateforme() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesSessionLocale("https://idp.example/", null, null, null));
    }

    @Test
    void doitRefuserUneSessionAuDelaDeSaDureeAbsolueMemeRenouvelee() throws JOSEException {
        // Arrange
        String ancienne = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", TENANT.valeur().toString())
                .claim("generation", 3).claim("auth_time", Instant.now().minus(Duration.ofHours(8)).getEpochSecond()));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(ancienne));
    }

    @Test
    void doitRefuserUneSessionSansInstantDAuthentification() throws JOSEException {
        // Arrange
        String sansAuthTime = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", TENANT.valeur().toString())
                .claim("generation", 3));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(sansAuthTime));
    }

    @Test
    void doitReconduireLInstantDAuthentificationDansLeJeton() {
        // Arrange
        Instant authentifieLe = Instant.now().minus(Duration.ofHours(1)).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        String jeton = new EmetteurSessionLocaleAdaptateur(CLE, horloge(Instant.now())).emettre(TENANT, new SujetUtilisateur("jtremblay"), locale(3),
                periode(authentifieLe)).jeton();

        // Act
        Jwt decode = decodeur(3).decode(jeton);

        // Assert
        assertThat(((Number) decode.getClaims().get("auth_time")).longValue()).isEqualTo(authentifieLe.getEpochSecond());
    }

    @Test
    void doitAccepterLaSessionUneSecondeAvantLaDureeAbsolueSurHorlogeFixe() throws JOSEException {
        // Arrange
        DecodeurSessionLocale decodeur = decodeur(3, horloge(AUTHENTIFIE_LE.plus(CLE.duree()).minusSeconds(1)));

        // Act
        Jwt decode = decodeur.decode(jetonAuthentifieAuMatin());

        // Assert
        assertThat(decode.getSubject()).isEqualTo("jtremblay");
    }

    @Test
    void doitRefuserLaSessionAuTermeExactDeLaDureeAbsolueSurHorlogeFixe() throws JOSEException {
        // Arrange
        DecodeurSessionLocale decodeur = decodeur(3, horloge(AUTHENTIFIE_LE.plus(CLE.duree())));
        String jeton = jetonAuthentifieAuMatin();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur.decode(jeton))
                .withMessageContaining(ValidateurDureeAbsolue.SESSION_ECHUE);
    }

    @Test
    void doitGarderLInstantDeLHorlogeInjecteeDansUnAutreFuseau() {
        // Arrange
        DecodeurSessionLocale.HorlogeDuJeton horlogeDuJeton = new DecodeurSessionLocale.HorlogeDuJeton(horloge(AUTHENTIFIE_LE));

        // Act
        java.time.Clock montreal = horlogeDuJeton.withZone(java.time.ZoneId.of("America/Toronto"));

        // Assert
        assertThat(horlogeDuJeton.getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(montreal.getZone()).isEqualTo(java.time.ZoneId.of("America/Toronto"));
        assertThat(montreal.instant()).isEqualTo(AUTHENTIFIE_LE);
    }

    @Test
    void doitLireLExpirationSurLHorlogeInjectee() throws JOSEException {
        // Arrange
        DecodeurSessionLocale decodeur = decodeur(3, horloge(AUTHENTIFIE_LE.plus(Duration.ofDays(2))));
        String jeton = jetonAuthentifieAuMatin();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur.decode(jeton)).withMessageContaining("expired");
    }
}
