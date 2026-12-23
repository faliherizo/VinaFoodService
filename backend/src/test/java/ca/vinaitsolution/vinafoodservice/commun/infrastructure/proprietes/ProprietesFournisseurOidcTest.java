package ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Fournisseur d'identité de démonstration accepté en profil local (ST-14). */
class ProprietesFournisseurOidcTest {

    @Test
    void doitEtreDesactiveSansEmetteurNiCles() {
        // Act
        ProprietesFournisseurOidc proprietes = new ProprietesFournisseurOidc(null, null, null);

        // Assert
        assertThat(proprietes.estConfigure()).isFalse();
        assertThat(proprietes.revendicationSujet()).isEqualTo("sub");
        assertThat(proprietes.ensembleEmetteurs()).isEmpty();
    }

    @Test
    void doitIgnorerLesEmetteursVidesEtExigerLesCles() {
        // Act
        ProprietesFournisseurOidc proprietes = new ProprietesFournisseurOidc(List.of(" ", "http://a/oidc/realms/r"), " ", "preferred_username");

        // Assert
        assertThat(proprietes.ensembleEmetteurs()).isEqualTo(Set.of("http://a/oidc/realms/r"));
        assertThat(proprietes.estConfigure()).isFalse();
    }

    @Test
    void doitEtreConfigureAvecEmetteursEtCles() {
        // Act
        ProprietesFournisseurOidc proprietes = new ProprietesFournisseurOidc(List.of("http://a/oidc/realms/r"), "http://k/certs",
                "preferred_username");

        // Assert
        assertThat(proprietes.estConfigure()).isTrue();
    }

    @Test
    void doitRefuserSansEmetteurMemeAvecDesCles() {
        // Act
        ProprietesFournisseurOidc proprietes = new ProprietesFournisseurOidc(List.of(), "http://k/certs", null);

        // Assert
        assertThat(proprietes.estConfigure()).isFalse();
    }

    @Test
    void doitRefuserUnEmetteurSansAdresseDeCles() {
        // Act
        ProprietesFournisseurOidc proprietes = new ProprietesFournisseurOidc(List.of("http://a/oidc/realms/r"), null, null);

        // Assert
        assertThat(proprietes.estConfigure()).isFalse();
    }
}
