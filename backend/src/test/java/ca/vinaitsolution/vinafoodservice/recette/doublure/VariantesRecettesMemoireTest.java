package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.publication.adaptateur.VariantesRecettesAdaptateur;

/** Contrat du port publié des variantes sur la doublure de lecture du bottin (en mémoire). */
class VariantesRecettesMemoireTest implements VariantesRecettesContrat {

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final VariantesRecettes variantes = new VariantesRecettesAdaptateur(new RecetteLectureMemoire(recettes), permission -> true);
    private final VariantesRecettes sansLecture = new VariantesRecettesAdaptateur(new RecetteLectureMemoire(recettes),
            permission -> false);

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public VariantesRecettes variantes() {
        return variantes;
    }

    @Override
    public VariantesRecettes variantesSansLecture() {
        return sansLecture;
    }
}
