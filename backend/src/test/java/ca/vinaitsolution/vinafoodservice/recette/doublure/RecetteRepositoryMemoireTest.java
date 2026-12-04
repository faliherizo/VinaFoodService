package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;

class RecetteRepositoryMemoireTest implements RecetteRepositoryContrat {

    private final RecetteRepositoryMemoire memoire = new RecetteRepositoryMemoire();

    @Override
    public RecetteRepository recettes() {
        return memoire;
    }
}
