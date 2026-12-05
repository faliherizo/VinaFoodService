package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Classements des mets contre PostgreSQL (RLS forcée), même contrat que la doublure. */
class ClassementMetsRepositoryAdaptateurTest extends IntegrationPostgres implements ClassementMetsRepositoryContrat {

    @Autowired
    private ClassementMetsRepository classements;

    @Autowired
    private ClassementsLecture lecture;

    @Override
    public ClassementMetsRepository classements() {
        return classements;
    }

    @Override
    public ClassementsLecture lecture() {
        return lecture;
    }
}
