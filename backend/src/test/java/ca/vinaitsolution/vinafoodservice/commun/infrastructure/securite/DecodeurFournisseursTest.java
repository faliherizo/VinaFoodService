package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.support.FournisseurOidcEssai;
import com.nimbusds.jwt.JWTClaimsSet;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Validation des jetons du fournisseur de chaque tenant (MT-12 a, CA-1 à CA-3 ; écarts E-03, E-05, E-06). */
class DecodeurFournisseursTest {

    private static final JwtDecoder AUTRE = jeton -> Jwt.withTokenValue(jeton).header("alg", "none").claim("decode-par", "defaut").build();
    private final UUID locataire = UUID.randomUUID();
    private final FournisseurOidcEssai essai = new FournisseurOidcEssai();
    private final FournisseurOidcEssai autre = new FournisseurOidcEssai();
    private final Map<String, FournisseurIdentiteVue> inscrits = new HashMap<>();
    private final DecodeurFournisseurs decodeur = new DecodeurFournisseurs(new Inscrits(inscrits),
            (tenant, identite) -> Optional.of("jtremblay").filter(sujet -> identite.sujet().equals("rattachee")),
            new AccesReseauFournisseur(true), AUTRE);

    /** Fournisseurs inscrits pour l'essai. */
    record Inscrits(Map<String, FournisseurIdentiteVue> parEmetteur) implements FournisseursIdentite {

        @Override
        public Optional<FournisseurIdentiteVue> actifParEmetteur(String emetteur) {
            return Optional.ofNullable(parEmetteur.get(emetteur));
        }

        @Override
        public Optional<FournisseurIdentiteVue> actifDuLocataire(LocataireId tenant) {
            return Optional.empty();
        }
    }

    @BeforeEach
    void inscrire() {
        inscrits.put(essai.emetteur(), essai.vue(locataire));
    }

    @AfterEach
    void arreter() {
        essai.close();
        autre.close();
    }

    @Test
    void doitDeduireLeTenantEtLeCompteDeLEmetteur() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee")));

        // Assert
        assertThat(jeton.getSubject()).isEqualTo("jtremblay");
        assertThat(jeton.getClaimAsString("locataire")).isEqualTo(locataire.toString());
        assertThat(jeton.getClaimAsString(RevendicationsJeton.SUJET_EXTERNE)).isEqualTo("rattachee");
        assertThat(jeton.getExpiresAt()).isNotNull();
    }

    @Test
    void doitDonnerUnSujetImpossibleAUnePersonneSansCompte() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("inconnue")));

        // Assert
        assertThat(jeton.getSubject()).isEqualTo("non rattache inconnue");
    }

    @Test
    void doitRecopierLesPreuvesDAuthentificationDuFournisseur() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee").claim("amr", List.of("pwd", "mfa")).claim("acrs", "c1")));

        // Assert
        assertThat(jeton.getClaimAsStringList(RevendicationsJeton.METHODES_VERIFIEES)).containsExactly("pwd", "mfa");
        assertThat(jeton.getClaimAsStringList(RevendicationsJeton.CONTEXTES_AUTHENTIFICATION)).containsExactly("c1");
    }

    @Test
    void doitIgnorerUnePreuveMalFormee() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee").claim("amr", List.of("pwd", 3)).claim("acrs", 7)));

        // Assert
        assertThat(jeton.getClaims()).doesNotContainKeys(RevendicationsJeton.METHODES_VERIFIEES,
                RevendicationsJeton.CONTEXTES_AUTHENTIFICATION);
    }

    @Test
    void doitIgnorerLesDroitsAnnoncesParLeFournisseur() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee").claim("portee", "plateforme")
                .claim("permissions", List.of("plateforme.locataires.administrer")).claim("groups", List.of("administrateurs"))));

        // Assert
        assertThat(jeton.getClaims()).doesNotContainKeys("portee", "permissions", "groups");
    }

    static Stream<Function<JWTClaimsSet.Builder, JWTClaimsSet.Builder>> alterations() {
        return Stream.of(jeton -> jeton.audience("autre-application"), jeton -> jeton.audience((String) null),
                jeton -> jeton.expirationTime(null), jeton -> jeton.expirationTime(new Date(0)), jeton -> jeton.claim("oid", null),
                jeton -> jeton.claim("oid", "deux mots"), jeton -> jeton.claim("locataire", UUID.randomUUID().toString()),
                jeton -> jeton.audience("00000003-0000-0000-c000-000000000000"));
    }

    @ParameterizedTest
    @MethodSource("alterations")
    void doitRefuserUnJetonAltere(Function<JWTClaimsSet.Builder, JWTClaimsSet.Builder> alteration) {
        // Arrange
        String jeton = essai.signer(alteration.apply(essai.personne("rattachee")));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }

    @Test
    void doitAccepterUnTenantAnnonceConforme() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee").claim("locataire", locataire.toString())));

        // Assert
        assertThat(jeton.getSubject()).isEqualTo("jtremblay");
    }

    @Test
    void doitRefuserLaSignatureDUnAutreFournisseur() {
        // Arrange
        String forge = autre.signer(essai.personne("rattachee"));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur.decode(forge));
    }

    @Test
    void doitConfierUnEmetteurNonInscritAuDecodeurParDefaut() {
        // Arrange
        inscrits.clear();

        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee")));

        // Assert
        assertThat(jeton.getClaimAsString("decode-par")).isEqualTo("defaut");
    }

    @Test
    void doitConfierUnJetonSansEmetteurAuDecodeurParDefaut() {
        // Act
        Jwt jeton = decodeur.decode(essai.signer(essai.personne("rattachee").issuer(null)));

        // Assert
        assertThat(jeton.getClaimAsString("decode-par")).isEqualTo("defaut");
    }

    @Test
    void doitRefuserSansSuivreUneRedirectionDesCles() {
        // Arrange
        inscrits.put(essai.emetteur(), avecCles(essai.adresseRedirigee()));
        String jeton = essai.signer(essai.personne("rattachee"));

        // Act
        Throwable refus = catchThrowable(() -> decodeur.decode(jeton));

        // Assert
        assertThat(refus).isInstanceOf(JwtException.class);
        assertThat(essai.lectures()).isZero();
    }

    @Test
    void doitRefuserUneAdresseDeClesIllisible() {
        // Arrange
        inscrits.put(essai.emetteur(), avecCles("sans-schema"));
        String jeton = essai.signer(essai.personne("rattachee"));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }

    @Test
    void doitGarderLesClesEnCache() {
        // Arrange
        decodeur.decode(essai.signer(essai.personne("rattachee")));

        // Act
        decodeur.decode(essai.signer(essai.personne("autre")));

        // Assert
        assertThat(essai.lectures()).isEqualTo(1);
    }

    @Test
    void doitLimiterLesRelecturesSurUneCleInconnue() {
        // Arrange
        String forge = essai.signer(essai.personne("rattachee"), "cle-inventee");
        List<ThrowingCallable> essais = List.of(() -> decodeur.decode(forge), () -> decodeur.decode(forge), () -> decodeur.decode(forge));

        // Act
        essais.forEach(tentative -> assertThatExceptionOfType(JwtException.class).isThrownBy(tentative));

        // Assert
        assertThat(essai.lectures()).isLessThanOrEqualTo(2);
    }

    @Test
    void doitAppliquerAussitotUneModificationDuFournisseur() {
        // Arrange
        String jeton = essai.signer(essai.personne("rattachee"));
        decodeur.decode(jeton);
        FournisseurIdentiteVue vue = essai.vue(locataire);
        inscrits.put(essai.emetteur(), new FournisseurIdentiteVue(vue.locataire(), vue.emetteur(), vue.clientId(), "nouvelle-audience",
                vue.adresseCles(), vue.revendicationSujet(), vue.etendue()));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }

    private FournisseurIdentiteVue avecCles(String adresse) {
        FournisseurIdentiteVue vue = essai.vue(locataire);
        return new FournisseurIdentiteVue(vue.locataire(), vue.emetteur(), vue.clientId(), vue.audience(), adresse,
                vue.revendicationSujet(), vue.etendue());
    }
}
