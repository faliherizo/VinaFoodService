package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentVue;

import java.util.List;

/** Contingents du tenant et leurs cédules (référentiel borné : 200 contingents, 1 000 cédules). */
public interface ContingentLecture {

    @ReferentielBorne
    List<ContingentVue> contingents(LocataireId locataire);
}
