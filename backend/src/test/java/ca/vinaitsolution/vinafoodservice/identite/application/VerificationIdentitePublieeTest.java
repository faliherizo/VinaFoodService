package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.VerificationIdentite;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur.VerificationIdentiteAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérification d'identité publiée aux modules (ADR 0054) sur le banc de la ré-authentification : la preuve d'un geste qui engage
 * (attestation de réception, validation d'un menu) est confirmée, refusée, ou indisponible hors des plages internes.
 */
class VerificationIdentitePublieeTest {

    private final AnnuaireBanc banc = new AnnuaireBanc();
    private final VerificationIdentiteAdaptateur verification = new VerificationIdentiteAdaptateur(banc.reauthentification());

    @Test
    void doitConfirmerLeBonMotDePasseDuCompteLocalDepuisUnePlageInterne() {
        // Arrange
        banc.compteLocal("mlocale");

        // Act
        VerificationIdentite.Resultat resultat = verification.verifier(AnnuaireBanc.TENANT, preuve(AnnuaireBanc.BON, "10.20.1.5"));

        // Assert
        assertThat(resultat).isEqualTo(VerificationIdentite.Resultat.CONFIRMEE);
    }

    @Test
    void doitRefuserUnMotDePasseFaux() {
        // Arrange
        banc.compteLocal("mlocale");

        // Act
        VerificationIdentite.Resultat resultat = verification.verifier(AnnuaireBanc.TENANT, preuve("Mauvais-2026", "10.20.1.5"));

        // Assert
        assertThat(resultat).isEqualTo(VerificationIdentite.Resultat.REFUSEE);
    }

    @Test
    void doitDireIndisponibleUneDemandeSansAdresseSourceInterne() {
        // Arrange
        banc.compteLocal("mlocale");

        // Act
        VerificationIdentite.Resultat resultat = verification.verifier(AnnuaireBanc.TENANT, new VerificationIdentite.Preuve("mlocale",
                "locale", AnnuaireBanc.BON, Optional.empty()));

        // Assert
        assertThat(resultat).isEqualTo(VerificationIdentite.Resultat.INDISPONIBLE);
    }

    private static VerificationIdentite.Preuve preuve(String motDePasse, String origine) {
        return new VerificationIdentite.Preuve("mlocale", "locale", motDePasse, Optional.of(origine));
    }
}
