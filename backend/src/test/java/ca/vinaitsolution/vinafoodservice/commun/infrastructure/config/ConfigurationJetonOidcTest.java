package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesEmetteurPlateforme;
import ca.vinaitsolution.vinafoodservice.support.FournisseurOidcEssai;
import ca.vinaitsolution.vinafoodservice.support.ChaineDecodageEssai;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Décodeur hors développement : audience exigée au démarrage, refus contrôlé (ADR 0036). */
class ConfigurationJetonOidcTest {

    private static final DecodeurFournisseursDoublure AUCUN = new DecodeurFournisseursDoublure();

    /** Aucun fournisseur de tenant. */
    static final class DecodeurFournisseursDoublure implements FournisseursIdentite {

        @Override
        public Optional<FournisseurIdentiteVue> actifParEmetteur(String emetteur) {
            return Optional.empty();
        }

        @Override
        public Optional<FournisseurIdentiteVue> actifDuLocataire(LocataireId locataire) {
            return Optional.empty();
        }
    }

    private final FournisseurOidcEssai essai = new FournisseurOidcEssai();

    @AfterEach
    void arreter() {
        essai.close();
    }

    private static JwtDecoder decodeur(ProprietesEmetteurPlateforme plateforme) {
        return new ConfigurationJetonOidc().decodeurJeton(plateforme, AUCUN, (tenant, identite) -> Optional.empty(),
                ChaineDecodageEssai.avecActifs(Set.of()));
    }

    @Test
    void doitRefuserUnJetonQuiNEstPasSigneParLeFournisseur() {
        // Arrange
        JwtDecoder decodeur = decodeur(new ProprietesEmetteurPlateforme("https://idp.invalid/", "https://idp.invalid/jwks", "vinafood-api", null));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("pas.un.jeton"));
    }

    @Test
    void doitRefuserSansErreurQuandLesClesSontInjoignables() {
        // Arrange
        JwtDecoder decodeur = decodeur(new ProprietesEmetteurPlateforme("https://idp.invalid/", "http://127.0.0.1:1/jwks", "vinafood-api", "sub"));
        String jeton = essai.signer(essai.personne("x"));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }

    @Test
    void doitRefuserDeDemarrerSansAudience() {
        // Arrange
        ProprietesEmetteurPlateforme sansAudience = new ProprietesEmetteurPlateforme("https://idp.invalid/", "https://idp.invalid/jwks", "", "sub");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> decodeur(sansAudience));
    }
}
