package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.MouvementRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.MouvementJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class MouvementRepositoryAdaptateurTest extends IntegrationPostgres implements MouvementRepositoryContrat {

    @Autowired
    private MouvementRepository mouvements;
    @Autowired
    private EntityManager entites;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private PlatformTransactionManager transactions;

    @Override
    public MouvementRepository mouvements() {
        return mouvements;
    }

    @Test
    void doitLireParJpaUnMouvementDuJournalSousSaCleComposee() {
        // Arrange
        MouvementInventaire mouvement = InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(),
                InventaireFabrique.entree(InventaireFabrique.denree(), "1", "2"), new Valorisation(InventaireFabrique.q("2"),
                        InventaireFabrique.q("2")));
        mouvements.ajouter(mouvement);
        MouvementJpa.Cle cle = new MouvementJpa.Cle(mouvement.ecriture().locataire().valeur(), mouvement.id().valeur());

        // Act
        MouvementJpa lu = new TransactionTemplate(transactions).execute(etat -> {
            portee.appliquer(mouvement.ecriture().locataire());
            return entites.find(MouvementJpa.class, cle);
        });

        // Assert
        assertThat(lu).isNotNull();
    }
}
