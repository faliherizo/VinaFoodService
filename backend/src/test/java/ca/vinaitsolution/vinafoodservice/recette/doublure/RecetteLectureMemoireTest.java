package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;

class RecetteLectureMemoireTest implements RecetteLectureContrat {

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final RecetteLectureMemoire lecture = new RecetteLectureMemoire(recettes);

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public RecetteLecture lecture() {
        return lecture;
    }
}
