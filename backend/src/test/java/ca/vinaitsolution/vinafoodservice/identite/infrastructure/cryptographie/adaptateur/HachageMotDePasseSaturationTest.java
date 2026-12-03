package ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import java.time.Duration;
import java.util.concurrent.Semaphore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * API4:2023 : les calculs Argon2id simultanés sont bornés ; saturé, le hachage refuse (503) de la même façon qu'il vérifie un compte réel
 * ou un compte inconnu (vérification factice), sans rien en déduire. Paramètres OWASP de coût contrôlés.
 */
class HachageMotDePasseSaturationTest {

    private static final Argon2PasswordEncoder ENCODEUR = new Argon2PasswordEncoder(16, 32, 1, 1024, 1);

    @Test
    void doitRefuserUnCompteReelEtUnCompteInconnuParLeMemeRefusQuandLaCapaciteEstAtteinte() {
        // Arrange
        Semaphore permis = new Semaphore(1);
        HachageMotDePasseAdaptateur hachage = new HachageMotDePasseAdaptateur(ENCODEUR, permis, Duration.ofMillis(10));
        EmpreinteMotDePasse empreinte = hachage.hacher(new MotDePasse("Hopital-2026"));
        permis.drainPermits();
        Throwable inconnu = catchThrowable(() -> hachage.verifierFactice(new MotDePasse("Hopital-2026")));

        // Act
        Throwable reel = catchThrowable(() -> hachage.verifier(new MotDePasse("Hopital-2026"), empreinte));

        // Assert
        assertThat(reel).isInstanceOf(CapaciteDepassee.class).hasMessage("identite.connexion.capacite-depassee");
        assertThat(inconnu).isInstanceOf(CapaciteDepassee.class).hasMessage(reel.getMessage());
    }

    @Test
    void doitRendreSonPermisApresChaqueCalcul() {
        // Arrange
        Semaphore permis = new Semaphore(1);
        HachageMotDePasseAdaptateur hachage = new HachageMotDePasseAdaptateur(ENCODEUR, permis, Duration.ofMillis(10));

        // Act
        hachage.hacher(new MotDePasse("Hopital-2026"));

        // Assert
        assertThat(permis.availablePermits()).isEqualTo(1);
    }

    @Test
    void doitRefuserSansAttendreSiLeFilEstInterrompu() {
        // Arrange
        HachageMotDePasseAdaptateur hachage = new HachageMotDePasseAdaptateur(ENCODEUR, new Semaphore(0), Duration.ofSeconds(30));
        Thread.currentThread().interrupt();

        // Act
        Throwable refus = catchThrowable(() -> hachage.hacher(new MotDePasse("Hopital-2026")));

        // Assert
        assertThat(refus).isInstanceOf(CapaciteDepassee.class);
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    void doitHacherAvecLesParametresMinimauxDeLOwasp() {
        // Act
        String empreinte = new HachageMotDePasseAdaptateur(1, Duration.ofSeconds(5)).hacher(new MotDePasse("Hopital-2026")).valeur();

        // Assert
        assertThat(empreinte).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
    }
}
