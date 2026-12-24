package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ParametresCoutContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Paramètres du coût par convive contre PostgreSQL (RLS forcée, VF-89), même contrat que la doublure. */
class ParametresCoutRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresCoutContrat {

    @Autowired
    private ParametresCoutRepository repository;

    @Autowired
    private ParametresCoutLecture lecture;

    @Override
    public ParametresCoutRepository repository() {
        return repository;
    }

    @Override
    public ParametresCoutLecture lecture() {
        return lecture;
    }
}
