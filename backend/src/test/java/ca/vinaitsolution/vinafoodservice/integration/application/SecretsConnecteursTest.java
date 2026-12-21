package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretRefuse;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/**
 * Secrets lus à chaud (VF-61, ADR 0188) : garde bornée mesurée par l'horloge injectée, relecture unique après un refus du fournisseur,
 * relecture bornée après une signature entrante refusée, rien de gardé après un échec du coffre. Secrets FICTIFS.
 */
class SecretsConnecteursTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("0f28a5e0-0000-4000-8000-000000000061"));
    private static final ReferenceSecret REFERENCE = new ReferenceSecret("fournisseur-essai");
    private static final SecretsConnecteurs.Reglages REGLAGES = new SecretsConnecteurs.Reglages(Duration.ofMinutes(5),
            Duration.ofSeconds(30));

    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-20T12:00:00Z"));
    private final AtomicReference<String> auCoffre = new AtomicReference<>("secret-1");
    private final AtomicBoolean joignable = new AtomicBoolean(true);
    private final AtomicInteger lectures = new AtomicInteger();
    private final CoffreSecrets coffre = (locataire, reference) -> {
        lectures.incrementAndGet();
        if (!joignable.get()) {
            throw new CoffreInjoignable();
        }
        return VersionsSecret.seule(new ValeurSecrete(auCoffre.get()));
    };
    private final SecretsConnecteurs secrets = new SecretsConnecteurs(coffre, horloge, REGLAGES);

    @Test
    void doitGarderUneLecturePendantLaDureeDeGarde() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        auCoffre.set("secret-2");
        horloge.avancer(Duration.ofMinutes(5).minusSeconds(1));

        // Act
        VersionsSecret versions = secrets.versions(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(versions.courante()).isEqualTo(new ValeurSecrete("secret-1"));
        assertThat(lectures).hasValue(1);
    }

    @Test
    void doitRelireLeCoffreALExpirationDeLaGardeSansRedemarrage() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        auCoffre.set("secret-2");
        horloge.avancer(Duration.ofMinutes(5));

        // Act
        VersionsSecret versions = secrets.versions(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(versions.courante()).isEqualTo(new ValeurSecrete("secret-2"));
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitRelireSiLHorlogeRecule() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        horloge.avancer(Duration.ofSeconds(-1));

        // Act
        secrets.versions(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitLireAChaqueUsageSansGarde() {
        // Arrange
        SecretsConnecteurs sansGarde = new SecretsConnecteurs(coffre, horloge, new SecretsConnecteurs.Reglages(Duration.ZERO,
                Duration.ZERO));
        sansGarde.versions(LOCATAIRE, REFERENCE);

        // Act
        sansGarde.versions(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitGarderChaqueSecretSousSonTenantEtSaReference() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        secrets.versions(LOCATAIRE, new ReferenceSecret("autre-reference"));

        // Act
        secrets.versions(new LocataireId(UUID.randomUUID()), REFERENCE);

        // Assert
        assertThat(lectures).hasValue(3);
        assertThat(secrets).hasToString("SecretsConnecteurs[3 secret(s) gardé(s)]");
    }

    @Test
    void doitUtiliserLaVersionCouranteSansRelireQuandLeFournisseurAccepte() {
        // Arrange
        List<ValeurSecrete> presentes = new ArrayList<>();

        // Act
        String resultat = secrets.utiliser(LOCATAIRE, REFERENCE, secret -> {
            presentes.add(secret);
            return "accepte";
        });

        // Assert
        assertThat(resultat).isEqualTo("accepte");
        assertThat(presentes).containsExactly(new ValeurSecrete("secret-1"));
        assertThat(lectures).hasValue(1);
    }

    @Test
    void doitRelireUneFoisEtRejouerQuandLeFournisseurRefuseLeSecret() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        auCoffre.set("secret-tourne");
        List<ValeurSecrete> presentes = new ArrayList<>();

        // Act
        String resultat = secrets.utiliser(LOCATAIRE, REFERENCE, accepteSeulement("secret-tourne", presentes));

        // Assert
        assertThat(resultat).isEqualTo("accepte");
        assertThat(presentes).containsExactly(new ValeurSecrete("secret-1"), new ValeurSecrete("secret-tourne"));
        assertThat(secrets.versions(LOCATAIRE, REFERENCE).courante()).isEqualTo(new ValeurSecrete("secret-tourne"));
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitEchouerApresUneSeuleRelectureQuandLeFournisseurRefuseEncore() {
        // Arrange
        List<ValeurSecrete> presentes = new ArrayList<>();

        // Act
        Throwable echec = catchThrowable(() -> secrets.utiliser(LOCATAIRE, REFERENCE, accepteSeulement("jamais-au-coffre", presentes)));

        // Assert
        assertThat(echec).isInstanceOf(SecretRefuse.class).extracting(code -> ((EchangeEchoue) code).code())
                .isEqualTo(EchangeEchoue.REFUS_FOURNISSEUR);
        assertThat(presentes).hasSize(2);
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitLaisserRemonterUnAutreEchecSansRelire() {
        // Act
        Throwable echec = catchThrowable(() -> secrets.utiliser(LOCATAIRE, REFERENCE, secret -> {
            throw new EchangeEchoue(EchangeEchoue.DELAI);
        }));

        // Assert
        assertThat(echec).isExactlyInstanceOf(EchangeEchoue.class).extracting(code -> ((EchangeEchoue) code).code())
                .isEqualTo(EchangeEchoue.DELAI);
        assertThat(lectures).hasValue(1);
    }

    @Test
    void doitRefuserUneRelectureAvantLeDelaiMinimal() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        auCoffre.set("secret-2");
        horloge.avancer(Duration.ofSeconds(29));

        // Act
        Optional<VersionsSecret> tropTot = secrets.relireSiPermis(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(tropTot).isEmpty();
        assertThat(lectures).hasValue(1);
    }

    @Test
    void doitPermettreUneRelectureAuDelaiMinimal() {
        // Arrange
        secrets.versions(LOCATAIRE, REFERENCE);
        auCoffre.set("secret-2");
        horloge.avancer(Duration.ofSeconds(30));

        // Act
        Optional<VersionsSecret> permise = secrets.relireSiPermis(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(permise).map(VersionsSecret::courante).contains(new ValeurSecrete("secret-2"));
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitPermettreLaRelectureDUnSecretJamaisLu() {
        // Act
        Optional<VersionsSecret> lue = secrets.relireSiPermis(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(lue).map(VersionsSecret::courante).contains(new ValeurSecrete("secret-1"));
    }

    @Test
    void doitNeRienGarderApresUnEchecDuCoffre() {
        // Arrange
        SecretsConnecteurs sansGarde = new SecretsConnecteurs(coffre, horloge, new SecretsConnecteurs.Reglages(Duration.ZERO,
                Duration.ofMinutes(1)));
        sansGarde.versions(LOCATAIRE, REFERENCE);
        joignable.set(false);
        Throwable echec = catchThrowable(() -> sansGarde.versions(LOCATAIRE, REFERENCE));
        joignable.set(true);
        auCoffre.set("secret-2");

        // Act
        Optional<VersionsSecret> relue = sansGarde.relireSiPermis(LOCATAIRE, REFERENCE);

        // Assert
        assertThat(echec).isInstanceOf(CoffreInjoignable.class);
        assertThat(relue).map(VersionsSecret::courante).contains(new ValeurSecrete("secret-2"));
        assertThat(sansGarde).hasToString("SecretsConnecteurs[1 secret(s) gardé(s)]");
    }

    @ParameterizedTest
    @CsvSource({"-1, 0", "0, -1"})
    void doitRefuserUneDureeNegative(long garde, long relecture) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SecretsConnecteurs.Reglages(Duration.ofSeconds(garde),
                Duration.ofSeconds(relecture)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueComposante(String manque, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().as(manque).isThrownBy(construction);
    }

    static Stream<Arguments> constructionsIncompletes() {
        HorlogeReglable horloge = new HorlogeReglable(Instant.EPOCH);
        CoffreSecrets coffre = (locataire, reference) -> VersionsSecret.seule(new ValeurSecrete("s"));
        return Stream.of(
                Arguments.of("garde", (ThrowingCallable) () -> new SecretsConnecteurs.Reglages(null, Duration.ZERO)),
                Arguments.of("relecture", (ThrowingCallable) () -> new SecretsConnecteurs.Reglages(Duration.ZERO, null)),
                Arguments.of("coffre", (ThrowingCallable) () -> new SecretsConnecteurs(null, horloge, REGLAGES)),
                Arguments.of("horloge", (ThrowingCallable) () -> new SecretsConnecteurs(coffre, null, REGLAGES)),
                Arguments.of("reglages", (ThrowingCallable) () -> new SecretsConnecteurs(coffre, horloge, null)));
    }

    /** Fournisseur qui n'accepte que ce secret et note chaque secret présenté. */
    private static SecretsConnecteurs.Usage<String> accepteSeulement(String attendu, List<ValeurSecrete> presentes) {
        return secret -> {
            presentes.add(secret);
            if (!secret.valeur().equals(attendu)) {
                throw new SecretRefuse(EchangeEchoue.REFUS_FOURNISSEUR);
            }
            return "accepte";
        };
    }
}
