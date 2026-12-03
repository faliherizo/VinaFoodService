package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des paramètres de session, exécuté contre la doublure et contre PostgreSQL (ADR 0009). */
public interface ParametresSessionContrat {

    ParametresSessionRepository parametres();

    @Test
    default void doitRelireEtRemplacerLesParametresDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(new ParametresSession(locataire, new DelaiInactivite(15)));

        // Act
        parametres().enregistrer(new ParametresSession(locataire, new DelaiInactivite(45)));

        // Assert
        assertThat(parametres().charger(locataire)).contains(new ParametresSession(locataire, new DelaiInactivite(45)));
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitRelireLaDureeAbsolueDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresSession stricts = new ParametresSession(locataire, new DelaiInactivite(30), Optional.of(new DureeAbsolueSession(120)));

        // Act
        parametres().enregistrer(stricts);

        // Assert
        assertThat(parametres().charger(locataire)).contains(stricts);
    }
}
