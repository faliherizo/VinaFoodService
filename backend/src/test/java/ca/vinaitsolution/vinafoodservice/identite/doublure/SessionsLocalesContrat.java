package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des sessions locales en vigueur (ADR 0039), exécuté contre la doublure et contre PostgreSQL (LSP) : seule la génération
 * courante d'un compte d'utilisateur actif, dans un tenant dont la connexion locale est active, ouvre une session.
 */
public interface SessionsLocalesContrat {

    SessionsLocales sessions();

    /** Compte d'un sujet pour une méthode ({@code locale} ou {@code annuaire}) : génération, utilisateur et mode actifs ou non. */
    record Compte(String sujet, String methode, int generation, Etats etats) {
    }

    /** Utilisateur actif, mode (connexion locale ou annuaire) actif dans le tenant. */
    record Etats(boolean estUtilisateurActif, boolean estModeActif) {
    }

    /** Utilisateur de ce sujet, avec son compte local, dans ce tenant. */
    void preparer(LocataireId locataire, Compte compte);

    @ParameterizedTest(name = "compte local : génération présentée {0}, utilisateur actif {1}, mode actif {2} → {3}")
    @CsvSource({"2, true, true, true", "1, true, true, false", "2, false, true, false", "2, true, false, false"})
    default void doitNAdmettreQueLaGenerationCouranteDUnCompteLocalActif(int presentee, boolean estUtilisateurActif,
                                                                         boolean estModeActif, boolean attendu) {
        // Act
        boolean enVigueur = verifier("locale", presentee, new Etats(estUtilisateurActif, estModeActif));

        // Assert
        assertThat(enVigueur).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "compte d'annuaire : génération présentée {0}, utilisateur actif {1}, annuaire actif {2} → {3}")
    @CsvSource({"2, true, true, true", "1, true, true, false", "2, false, true, false", "2, true, false, false"})
    default void doitNAdmettreQueLaGenerationCouranteDUnCompteDAnnuaireActif(int presentee, boolean estUtilisateurActif,
                                                                              boolean estModeActif, boolean attendu) {
        // Act
        boolean enVigueur = verifier("annuaire", presentee, new Etats(estUtilisateurActif, estModeActif));

        // Assert
        assertThat(enVigueur).isEqualTo(attendu);
    }

    /**
     * Prépare un compte de génération 2 pour cette méthode, puis vérifie la génération présentée ; une session d'un autre tenant, d'une
     * autre méthode ou d'une méthode inconnue n'est jamais en vigueur.
     */
    private boolean verifier(String methode, int presentee, Etats etats) {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        String sujet = "s-" + UUID.randomUUID().toString().substring(0, 8);
        preparer(locataire, new Compte(sujet, methode, 2, etats));
        assertThat(sessions().estEnVigueur(new LocataireId(UUID.randomUUID()), sujet, methode, 2)).isFalse();
        assertThat(sessions().estEnVigueur(locataire, sujet, "locale".equals(methode) ? "annuaire" : "locale", 2)).isFalse();
        assertThat(sessions().estEnVigueur(locataire, sujet, "inconnue", 2)).isFalse();
        return sessions().estEnVigueur(locataire, sujet, methode, presentee);
    }
}
