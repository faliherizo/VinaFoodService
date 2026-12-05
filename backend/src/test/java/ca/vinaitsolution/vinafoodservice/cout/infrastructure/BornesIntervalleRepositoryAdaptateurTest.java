package ca.vinaitsolution.vinafoodservice.cout.infrastructure;

import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;
import ca.vinaitsolution.vinafoodservice.cout.doublure.BornesIntervalleRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du dépôt des bornes contre PostgreSQL : RLS forcée, écriture conditionnelle sur la version lue (ADR 0040). */
class BornesIntervalleRepositoryAdaptateurTest extends IntegrationPostgres implements BornesIntervalleRepositoryContrat {

    @Autowired
    private BornesIntervalleRepository bornes;

    @Autowired
    private BornesLecture lecture;

    @Override
    public BornesIntervalleRepository bornes() {
        return bornes;
    }

    @Override
    public BornesLecture lecture() {
        return lecture;
    }
}
