package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Règles de composition contre PostgreSQL (RLS forcée), même contrat que la doublure. */
class RegleCompositionRepositoryAdaptateurTest extends IntegrationPostgres implements RegleCompositionRepositoryContrat {

    @Autowired
    private RegleCompositionRepository regles;

    @Autowired
    private ReglesLecture lecture;

    @Override
    public RegleCompositionRepository regles() {
        return regles;
    }

    @Override
    public ReglesLecture lecture() {
        return lecture;
    }
}
