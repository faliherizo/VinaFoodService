package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du code public des tenants (connexion locale), exécuté contre la doublure et contre le registre PostgreSQL (LSP). */
public interface CodesLocatairesContrat {

    CodesLocataires codes();

    /** Inscrit un tenant de ce code, actif ou suspendu. */
    LocataireId inscrire(String code, boolean estActif);

    private static String codeNeuf() {
        return "c-" + UUID.randomUUID().toString().substring(0, 18);
    }

    @Test
    default void doitTrouverUnTenantActifParSonCodeEtLeCodeParLeTenant() {
        // Arrange
        String code = codeNeuf();
        LocataireId locataire = inscrire(code, true);

        // Act
        Optional<LocataireId> trouve = codes().actifParCode(code);

        // Assert
        assertThat(trouve).contains(locataire);
        assertThat(codes().codeDe(locataire)).contains(code);
    }

    @Test
    default void doitTaireUnTenantSuspenduCommeUnCodeInconnu() {
        // Arrange
        String code = codeNeuf();
        inscrire(code, false);

        // Act
        Optional<LocataireId> suspendu = codes().actifParCode(code);

        // Assert
        assertThat(suspendu).isEmpty();
        assertThat(codes().actifParCode(codeNeuf())).isEmpty();
        assertThat(codes().codeDe(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
