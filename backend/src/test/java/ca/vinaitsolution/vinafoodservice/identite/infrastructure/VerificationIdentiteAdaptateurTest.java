package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.VerificationIdentite;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur.VerificationIdentiteAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérification d'identité publiée (VM-13) : une session sans méthode à mot de passe (fournisseur externe) ne peut rien prouver, sans
 * même consulter la ré-authentification. Les issues confirmée, refusée et hors réseau sont prouvées par {@code VerificationIdentitePublieeTest}.
 */
class VerificationIdentiteAdaptateurTest {

    @Test
    void doitDireIndisponibleUneSessionSansMethodeAMotDePasse() {
        // Arrange
        VerificationIdentiteAdaptateur adaptateur = new VerificationIdentiteAdaptateur(null);

        // Act
        VerificationIdentite.Resultat resultat = adaptateur.verifier(new LocataireId(UUID.randomUUID()),
                new VerificationIdentite.Preuve("pharmacienne", "oidc", "secret", Optional.empty()));

        // Assert
        assertThat(resultat).isEqualTo(VerificationIdentite.Resultat.INDISPONIBLE);
    }

    @Test
    void doitTaireLeMotDePasseDeLaPreuve() {
        // Act
        String texte = new VerificationIdentite.Preuve("pharmacienne", "locale", "secret", Optional.of("10.0.0.1")).toString();

        // Assert
        assertThat(texte).doesNotContain("secret").contains("locale");
    }
}
