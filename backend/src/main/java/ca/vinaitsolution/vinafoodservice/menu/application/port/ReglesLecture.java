package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;

import java.util.List;

/** Règles de composition du tenant (au plus 30), actives ou non, par stratégie puis identifiant. */
public interface ReglesLecture {

    @ReferentielBorne
    List<RegleVue> regles(LocataireId locataire);

    /** Règles actives du tenant (au plus 30), avec leur version courante, telles qu'une approbation les fige (VF-90). */
    @ReferentielBorne
    List<RegleFigee> enVigueur(LocataireId locataire);

    /** Règles actives du tenant (au plus 30), telles que le contrôle d'un cycle les applique ; leur portée n'est pas filtrée. */
    @ReferentielBorne
    default List<RegleAppliquee> actives(LocataireId locataire) {
        return enVigueur(locataire).stream().map(RegleFigee::regle).toList();
    }
}
