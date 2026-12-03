package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeLocataireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du registre des tenants, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface LocataireRepositoryContrat {

    LocataireRepository locataires();

    @Test
    default void doitRelireUnTenantSuspendu() {
        // Arrange
        Locataire locataire = LocataireFabrique.locataire(LocataireFabrique.codeUnique());
        locataires().ajouter(locataire);
        locataire.suspendre(new MotifSuspension("Contrat résilié par l'établissement"));
        locataires().mettreAJour(locataire);

        // Act
        Optional<Locataire> relu = locataires().charger(locataire.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(locataire);
    }

    @Test
    default void doitNeRienRelireDUnTenantInconnu() {
        // Act
        Optional<Locataire> relu = locataires().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDejaInscrit() {
        // Arrange
        String code = LocataireFabrique.codeUnique();
        locataires().ajouter(LocataireFabrique.locataire(code));
        Locataire doublon = LocataireFabrique.locataire(code);

        // Act & Assert
        assertThatExceptionOfType(CodeLocataireDejaUtilise.class).isThrownBy(() -> locataires().ajouter(doublon));
    }
}
