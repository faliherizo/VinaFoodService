package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Les doublures en mémoire du module tiennent les mêmes contrats que les adaptateurs PostgreSQL. */
class SynchronisationMemoireTest {

    @Nested
    class Journal implements OperationsSynchroniseesRepositoryContrat {

        private final OperationsSynchroniseesMemoire memoire = new OperationsSynchroniseesMemoire();

        @Override
        public OperationsSynchroniseesRepository journal() {
            return memoire;
        }

        @Test
        void doitLibererUneCleAnnulee() {
            // Arrange
            LocataireId locataire = new LocataireId(UUID.randomUUID());
            OperationId cle = new OperationId(UUID.randomUUID());
            memoire.reserver(locataire, OperationsSynchroniseesRepositoryContrat.operation(cle));
            memoire.annuler(locataire, cle);

            // Act
            boolean reservee = memoire.reserver(locataire, OperationsSynchroniseesRepositoryContrat.operation(cle));

            // Assert
            assertThat(reservee).isTrue();
        }
    }

    @Nested
    class Parametres implements ParametresSynchronisationRepositoryContrat {

        private final ParametresSynchronisationMemoire memoire = new ParametresSynchronisationMemoire();

        @Override
        public ParametresSynchronisationRepository parametres() {
            return memoire;
        }

        @Override
        public LocataireId tenant() {
            return new LocataireId(UUID.randomUUID());
        }
    }
}
