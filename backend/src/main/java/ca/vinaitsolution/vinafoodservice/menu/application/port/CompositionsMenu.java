package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsComposeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Composition prévue des mets, vue des recommandations (couche anticorruption vers le bottin, VF-19) : type de plat et denrées. Un
 * mets inconnu, d'un autre tenant ou sans version active est absent.
 */
public interface CompositionsMenu {

    @LectureComposeeBornee(borne = "les mets demandés : au plus 500 (cycle, candidats, surplus)")
    Map<RecetteId, MetsComposeVue> composes(LocataireId locataire, Set<RecetteId> recettes);

    /** Mets actifs de ce type de plat, par nom, au plus {@code maximum} : les candidats d'une recommandation. */
    @LectureComposeeBornee(borne = "au plus « maximum » (≤ 20) mets d'un type de plat")
    List<MetsComposeVue> candidats(LocataireId locataire, TypePlatId typePlat, int maximum);
}
