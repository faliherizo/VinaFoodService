package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CanalFournisseurRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du canal d'envoi contre PostgreSQL réel (VF-09). */
class CanalFournisseurRepositoryAdaptateurTest extends IntegrationPostgres implements CanalFournisseurRepositoryContrat {

    @Autowired
    private CanalFournisseurRepository canaux;

    @Autowired
    private CanalFournisseurLecture lecture;

    @Override
    public CanalFournisseurRepository canaux() {
        return canaux;
    }

    @Override
    public CanalFournisseurLecture lecture() {
        return lecture;
    }
}
