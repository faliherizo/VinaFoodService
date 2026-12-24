package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.doublure.VariantesRecettesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du port publié des variantes contre PostgreSQL (RLS forcée : un autre tenant ne lit rien). */
class VariantesRecettesAdaptateurTest extends IntegrationPostgres implements VariantesRecettesContrat {

    @Autowired
    private RecetteRepository recettes;

    @Autowired
    private VariantesRecettes variantes;

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public VariantesRecettes variantes() {
        return variantes;
    }
}
