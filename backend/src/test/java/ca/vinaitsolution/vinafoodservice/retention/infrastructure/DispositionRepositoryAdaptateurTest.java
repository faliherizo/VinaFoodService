package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DispositionRepository;
import ca.vinaitsolution.vinafoodservice.retention.doublure.DispositionRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des demandes de disposition contre Spring Data JPA et PostgreSQL réel (RLS forcée, approbation par une autre personne). */
class DispositionRepositoryAdaptateurTest extends IntegrationPostgres implements DispositionRepositoryContrat {

    @Autowired
    private DispositionRepository dispositions;

    @Autowired
    private DispositionLecture lecture;

    @Override
    public DispositionRepository dispositions() {
        return dispositions;
    }

    @Override
    public DispositionLecture lecture() {
        return lecture;
    }
}
