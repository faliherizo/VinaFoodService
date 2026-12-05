package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ParametresNutritionRepositoryContrat;
import org.springframework.beans.factory.annotation.Autowired;

/** Le contrat des paramètres de nutrition tenu par PostgreSQL : écriture conditionnelle, RLS forcée (VF-05b). */
class ParametresNutritionRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresNutritionRepositoryContrat {

    @Autowired
    private ParametresNutritionRepository parametres;

    @Override
    public ParametresNutritionRepository parametres() {
        return parametres;
    }
}
