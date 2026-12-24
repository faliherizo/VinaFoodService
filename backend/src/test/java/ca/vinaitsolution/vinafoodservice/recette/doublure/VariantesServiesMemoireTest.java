package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;

/** Contrat du port publié des variantes servies sur la doublure en mémoire. */
class VariantesServiesMemoireTest implements VariantesServiesContrat {

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final DenreesNommees denrees = new DenreesNommees();
    private final VariantesServies variantes = new VariantesServiesMemoire(recettes, denrees);

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public VariantesServies variantes() {
        return variantes;
    }

    @Override
    public DenreesNommees denrees() {
        return denrees;
    }
}
