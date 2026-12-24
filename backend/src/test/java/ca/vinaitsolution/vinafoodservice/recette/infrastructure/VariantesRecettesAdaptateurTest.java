package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.doublure.VariantesRecettesContrat;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.publication.adaptateur.VariantesRecettesAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Contrat du port publié des variantes contre PostgreSQL (RLS forcée : un autre tenant ne lit rien) ; la portée de la requête, fermée
 * hors requête authentifiée, est fixée ici (ouverte ou fermée) — le câblage réel est prouvé par {@code CoutVariantesControllerTest}.
 */
class VariantesRecettesAdaptateurTest extends IntegrationPostgres implements VariantesRecettesContrat {

    @Autowired
    private RecetteRepository recettes;

    @Autowired
    private RecetteLecture lecture;

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public VariantesRecettes variantes() {
        return new VariantesRecettesAdaptateur(lecture, permission -> true);
    }

    @Override
    public VariantesRecettes variantesSansLecture() {
        return new VariantesRecettesAdaptateur(lecture, permission -> false);
    }
}
