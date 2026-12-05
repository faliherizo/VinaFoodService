package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;

class ParametresNutritionRepositoryMemoireTest implements ParametresNutritionRepositoryContrat {

    private final ParametresNutritionRepositoryMemoire memoire = new ParametresNutritionRepositoryMemoire();

    @Override
    public ParametresNutritionRepository parametres() {
        return memoire;
    }
}
