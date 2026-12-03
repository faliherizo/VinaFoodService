package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionDemonstrationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionDemonstrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerProfilsDemonstrationRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerProfilsDemonstrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProfilDemonstrationVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionDemonstrationVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.developpement.adaptateur.SessionsDemonstrationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionDemonstration;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionDemonstration.Profil;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Profils de démonstration déclarés, jetons signés lisibles par le décodeur local, profil inconnu refusé (ADR 0018). */
class SessionsDemonstrationAdaptateurTest {

    private static final String SECRET = "secret-de-test-vinafood-non-confidentiel-de-32-octets";
    private static final String TENANT = "0f3c2b1a-0000-4000-8000-0000000000de";
    private static final Instant MAINTENANT = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    private static final Profil LOCATAIRE = new Profil("tenant", Map.of("fr-CA", "Utilisatrice"), "demo", TENANT, null);
    private static final Profil PLATEFORME = new Profil("plateforme", null, "operateur", " ", List.of("plateforme.locataires.lire"));

    private final SessionsDemonstrationAdaptateur sessions = new SessionsDemonstrationAdaptateur(
            new ProprietesConnexionDemonstration(Duration.ofHours(2), List.of(LOCATAIRE, PLATEFORME)), SECRET, new Horloge() {
                @Override
                public Instant maintenant() {
                    return MAINTENANT;
                }

                @Override
                public LocalDate aujourdhui() {
                    return LocalDate.ofInstant(MAINTENANT, ZoneOffset.UTC);
                }
            });

    private static Jwt decoder(SessionDemonstrationVue session) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .build();
        decodeur.setJwtValidator(JwtValidators.createDefault());
        return decodeur.decode(session.jeton());
    }

    @Test
    void doitProposerLesProfilsDeclaresAvecLeurPortee() {
        // Act
        List<ProfilDemonstrationVue> profils = new ListerProfilsDemonstrationGestionnaire(sessions).traiter(new ListerProfilsDemonstrationRequete());

        // Assert
        assertThat(profils).containsExactly(new ProfilDemonstrationVue("tenant", Map.of("fr-CA", "Utilisatrice"), "locataire"),
                new ProfilDemonstrationVue("plateforme", Map.of(), "plateforme"));
    }

    @Test
    void doitSignerUnJetonDeTenantSansPermissions() {
        // Act
        SessionDemonstrationVue session = new OuvrirSessionDemonstrationGestionnaire(sessions).traiter(new OuvrirSessionDemonstrationCommande("tenant"));

        // Assert
        Jwt jeton = decoder(session);
        assertThat(jeton.getSubject()).isEqualTo("demo");
        assertThat(jeton.getClaimAsString("locataire")).isEqualTo(TENANT);
        assertThat(jeton.hasClaim("permissions")).isFalse();
        assertThat(jeton.getExpiresAt()).isEqualTo(MAINTENANT.plus(Duration.ofHours(2))).isEqualTo(session.expireLe());
        assertThat(session.toString()).doesNotContain(session.jeton());
    }

    @Test
    void doitSignerUnJetonDePlateformeAvecSesPermissions() {
        // Act
        SessionDemonstrationVue session = new OuvrirSessionDemonstrationGestionnaire(sessions).traiter(new OuvrirSessionDemonstrationCommande("plateforme"));

        // Assert
        Jwt jeton = decoder(session);
        assertThat(jeton.getClaimAsString("portee")).isEqualTo("plateforme");
        assertThat(jeton.getClaimAsStringList("permissions")).containsExactly("plateforme.locataires.lire");
        assertThat(jeton.hasClaim("locataire")).isFalse();
    }

    @Test
    void doitRefuserUnProfilInconnuOuAbsent() {
        // Arrange
        OuvrirSessionDemonstrationGestionnaire ouverture = new OuvrirSessionDemonstrationGestionnaire(sessions);

        // Act & Assert
        assertThatExceptionOfType(RessourceIntrouvable.class).isThrownBy(() -> ouverture.traiter(new OuvrirSessionDemonstrationCommande(null)))
                .extracting(RessourceIntrouvable::code).isEqualTo(OuvrirSessionDemonstrationGestionnaire.PROFIL_INCONNU);
    }

    @Test
    void doitAppliquerLesValeursParDefautDesProprietes() {
        // Act
        ProprietesConnexionDemonstration proprietes = new ProprietesConnexionDemonstration(null, null);

        // Assert
        assertThat(proprietes.duree()).isEqualTo(Duration.ofHours(8));
        assertThat(proprietes.profils()).isEmpty();
        assertThat(new Profil("p", null, "s", null, null).estPlateforme()).isTrue();
    }
}
