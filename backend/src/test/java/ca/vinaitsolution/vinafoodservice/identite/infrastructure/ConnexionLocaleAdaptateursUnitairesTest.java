package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurJetonReinitialisationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.courriel.adaptateur.EnvoiLienReinitialisationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.HachageMotDePasseAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionLocale;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.StaticMessageSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Hachage Argon2id, jeton de réinitialisation et courriel du lien (VM-02, ADR 0039). */
class ConnexionLocaleAdaptateursUnitairesTest {

    private static final HachageMotDePasseAdaptateur HACHAGE = new HachageMotDePasseAdaptateur(4, java.time.Duration.ofSeconds(5));

    @AfterEach
    void oublierLaLangue() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void doitHacherEnArgon2idSaleSansJamaisConserverLeMotDePasse() {
        // Arrange
        MotDePasse motDePasse = new MotDePasse("Hopital-2026");

        // Act
        EmpreinteMotDePasse empreinte = HACHAGE.hacher(motDePasse);

        // Assert
        assertThat(empreinte.valeur()).startsWith("$argon2id$v=19$m=19456,t=2,p=1$").doesNotContain("Hopital-2026");
        assertThat(HACHAGE.hacher(motDePasse)).isNotEqualTo(empreinte);
        assertThat(HACHAGE.verifier(motDePasse, empreinte)).isTrue();
        assertThat(HACHAGE.verifier(new MotDePasse("Hopital-2027"), empreinte)).isFalse();
    }

    @Test
    void doitVerifierUnMotDePasseContreLEmpreinteFactice() {
        // Act
        HACHAGE.verifierFactice(new MotDePasse("factice-pour-temps-constant"));

        // Assert
        assertThat(HACHAGE.verifier(new MotDePasse("x"), HACHAGE.hacher(new MotDePasse("x")))).isTrue();
    }

    @Test
    void doitProduireDesJetonsImprevisiblesEtUneEmpreinteStable() {
        // Arrange
        GenerateurJetonReinitialisationAdaptateur generateur = new GenerateurJetonReinitialisationAdaptateur(GenerateurJetonReinitialisationAdaptateur.SHA_256);

        // Act
        JetonReinitialisation jeton = generateur.nouveau();

        // Assert
        assertThat(jeton.reveler()).hasSize(43).isNotEqualTo(generateur.nouveau().reveler());
        assertThat(generateur.empreinte(jeton)).matches("[0-9a-f]{64}").isEqualTo(generateur.empreinte(jeton));
        assertThat(generateur.empreinte(new JetonReinitialisation("a".repeat(43))))
                .isEqualTo("66d34fba71f8f450f7e45598853e53bfc23bbd129027cbb131a2f4ffd7878cd0");
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteIndisponible() {
        // Arrange
        GenerateurJetonReinitialisationAdaptateur generateur = new GenerateurJetonReinitialisationAdaptateur("INCONNU-512");
        JetonReinitialisation jeton = generateur.nouveau();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> generateur.empreinte(jeton));
    }

    @Test
    void doitEnvoyerLeLienAvecLeJetonDansLeFragmentEtDansLaLangueDeLaRequete() {
        // Arrange
        StaticMessageSource messages = new StaticMessageSource();
        messages.addMessage("identite.reinitialisation.courriel.sujet", Locale.CANADA, "Set your password");
        messages.addMessage("identite.reinitialisation.courriel.corps", Locale.CANADA, "Open {0} within {1} minutes");
        LocaleContextHolder.setLocale(Locale.CANADA);
        List<CourrielVue> envoyes = new ArrayList<>();
        ExpediteurCourriel expediteur = courriel -> {
            envoyes.add(courriel);
            return ExpediteurCourriel.Resultat.ENVOYE;
        };
        EnvoiLienReinitialisationAdaptateur envoi = new EnvoiLienReinitialisationAdaptateur(expediteur, messages,
                ProprietesConnexionLocale.avecAdresse("https://vinafood.example/"), Runnable::run);

        // Act
        envoi.envoyer(new CourrielCompte("j@exemple.qc.ca"), new CodeOrganisation("camp-nord"), new JetonReinitialisation("b".repeat(43)),
                Duration.ofMinutes(15));

        // Assert
        assertThat(envoyes).containsExactly(new CourrielVue("j@exemple.qc.ca", "Set your password",
                "Open https://vinafood.example/connexion/reinitialisation?organisation=camp-nord#jeton=" + "b".repeat(43)
                        + " within 15 minutes"));
    }

    @Test
    void doitAccepterUneAdresseDApplicationAbsente() {
        // Act
        ProprietesConnexionLocale proprietes = ProprietesConnexionLocale.avecAdresse(null);

        // Assert
        assertThat(proprietes.adresseApplication()).isEmpty();
    }
}
