package ca.vinaitsolution.vinafoodservice.isolation;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.DescriptionJpa;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.RegionJpa;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat de la portée du tenant, à exécuter contre l'adaptateur de chaque SGBD (ADR 0189). Les requêtes sont en HQL et, à dessein,
 * <strong>sans filtre de tenant</strong> : seule l'isolation de la base est à l'épreuve.
 */
public interface PorteeLocataireContrat {

    PorteeLocataire portee();

    TransactionTemplate transaction();

    EntityManager entites();

    @Test
    default void doitExigerUneTransaction() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> portee().appliquer(locataire));
    }

    @Test
    default void doitNeMontrerQueLesLignesDuTenantPose() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID sienne = region(locataire, locataire);
        LocataireId voisin = new LocataireId(UUID.randomUUID());
        region(voisin, voisin);

        // Act
        var visibles = transaction().execute(statut -> {
            portee().appliquer(locataire);
            return entites().createQuery("select r.id from RegionJpa r", UUID.class).getResultList();
        });

        // Assert
        assertThat(visibles).containsExactly(sienne);
    }

    @Test
    default void doitNeRienMontrerALaTransactionSuivanteQuiNePoseAucunTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        region(locataire, locataire);

        // Act
        Long visibles = transaction().execute(statut -> entites().createQuery("select count(r) from RegionJpa r", Long.class)
                .getSingleResult());

        // Assert
        assertThat(visibles).isZero();
    }

    @Test
    default void doitRefuserLEcritureDUneLigneDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act
        Throwable refus = catchThrowable(() -> region(locataire, voisin));

        // Assert
        assertThat(refus).isNotNull();
        assertThat(transaction().<Long>execute(statut -> {
            portee().appliquer(voisin);
            return entites().createQuery("select count(r) from RegionJpa r", Long.class).getSingleResult();
        })).isZero();
    }

    /** Enregistre, sous la portée du premier tenant, une région qui appartient au second. */
    private UUID region(LocataireId pose, LocataireId proprietaire) {
        UUID id = UUID.randomUUID();
        transaction().executeWithoutResult(statut -> {
            portee().appliquer(pose);
            entites().persist(new RegionJpa(new RegionJpa.Cle(proprietaire.valeur(), id), new DescriptionJpa("NORD", "Région Nord")));
            entites().flush();
        });
        return id;
    }
}
