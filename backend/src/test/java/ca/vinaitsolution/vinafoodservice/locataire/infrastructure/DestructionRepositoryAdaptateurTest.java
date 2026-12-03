package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrat du registre des destructions contre Spring Data JPA et PostgreSQL (portée plateforme). */
class DestructionRepositoryAdaptateurTest extends IntegrationPostgres implements DestructionRepositoryContrat {

    @Autowired
    private DestructionRepository destructions;

    @Override
    public DestructionRepository destructions() {
        return destructions;
    }

    @Override
    public LocataireId tenantInscrit() {
        UUID locataire = UUID.randomUUID();
        Jetons.inscrire(locataire);
        return new LocataireId(locataire);
    }
}
