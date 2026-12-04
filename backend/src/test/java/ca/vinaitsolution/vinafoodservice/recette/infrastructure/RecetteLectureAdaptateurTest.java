package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteLectureContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du port de lecture des recettes contre PostgreSQL : filtres et pagination en base. */
class RecetteLectureAdaptateurTest extends IntegrationPostgres implements RecetteLectureContrat {

    @Autowired
    private RecetteRepository recettes;

    @Autowired
    private RecetteLecture lecture;

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public RecetteLecture lecture() {
        return lecture;
    }
}
