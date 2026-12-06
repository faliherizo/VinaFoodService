package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.List;
import java.util.Set;

/** Classements par familles des mets demandés ; un mets jamais classé est absent. */
public interface ClassementsLecture {

    @LectureComposeeBornee(borne = "les mets demandés : une page de 100 ou les mets d'un cycle (≤ 500)")
    List<ClassementVue> familles(LocataireId locataire, Set<RecetteId> recettes);
}
