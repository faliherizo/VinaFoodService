package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.NumerosCommandeRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CompteurCommandeJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du compteur des numéros contre PostgreSQL réel : insertion ou incrément atomique (VF-09). L'adaptateur n'écrit et ne lit la
 * ligne que par HQL ; l'entité est confrontée ici au schéma réel (clé tenant et année, rang), sous la RLS.
 */
class NumerosCommandeRepositoryAdaptateurTest extends IntegrationPostgres implements NumerosCommandeRepositoryContrat {

    @Autowired
    private NumerosCommandeRepository numeros;
    @Autowired
    private EntityManager entites;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private TransactionTemplate transaction;

    @Override
    public NumerosCommandeRepository numeros() {
        return numeros;
    }

    @Test
    void doitRelireParSaCleLeDernierRangAttribueDansLAnnee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        numeros.prochain(locataire, 2026);
        numeros.prochain(locataire, 2026);

        // Act
        Optional<Integer> dernier = dernier(locataire, locataire, 2026);

        // Assert
        assertThat(dernier).contains(2);
    }

    @Test
    void doitCacherLeCompteurAUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        numeros.prochain(locataire, 2026);

        // Act
        Optional<Integer> dernier = dernier(new LocataireId(UUID.randomUUID()), locataire, 2026);

        // Assert
        assertThat(dernier).isEmpty();
    }

    /** Charge l'entité du compteur dans la portée de {@code portee} : pour un autre tenant, c'est la base qui cache la ligne. */
    private Optional<Integer> dernier(LocataireId tenant, LocataireId proprietaire, int annee) {
        return transaction.execute(statut -> {
            portee.appliquer(tenant);
            return Optional.ofNullable(entites.find(CompteurCommandeJpa.class, new CompteurCommandeJpa.Cle(proprietaire.valeur(), annee)))
                    .map(CompteurCommandeJpa::dernier);
        });
    }
}
