package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;

import java.util.List;

/** Règles de composition du tenant (au plus 30), actives ou non, par stratégie puis identifiant. */
public interface ReglesLecture {

    @ReferentielBorne
    List<RegleVue> regles(LocataireId locataire);

    /** Règles actives du tenant (au plus 30), telles que le contrôle d'un cycle les applique. */
    @ReferentielBorne
    List<RegleAppliquee> actives(LocataireId locataire);
}
