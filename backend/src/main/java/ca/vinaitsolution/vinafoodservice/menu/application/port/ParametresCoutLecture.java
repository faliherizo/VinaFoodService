package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ParametresCoutVue;

/** Stratégie du coût par convive retenue par le tenant, telle que les requêtes la lisent (VF-89, ADR 0003). */
public interface ParametresCoutLecture {

    /** Les parts égales à la version 0 tant que le tenant n'a rien fixé. */
    @LectureComposeeBornee(borne = "une ligne par tenant")
    ParametresCoutVue parametres(LocataireId locataire);
}
