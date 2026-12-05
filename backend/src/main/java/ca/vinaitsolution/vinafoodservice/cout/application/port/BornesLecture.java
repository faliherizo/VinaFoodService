package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;

import java.util.List;

/** Lecture des bornes d'intervalle du tenant (CQRS : aucune lecture ne charge l'agrégat). */
public interface BornesLecture {

    /** Une par type de plat borné, triées par identifiant de type : bornées par le catalogue des types de plat. */
    @ReferentielBorne
    List<BornesIntervalleVue> toutes(LocataireId locataire);
}
