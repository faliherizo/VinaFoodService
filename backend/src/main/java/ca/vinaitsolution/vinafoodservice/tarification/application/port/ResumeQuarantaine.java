package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;

/** Ce qui attend la conseillère : lignes en quarantaine, listes en examen et listes rejetées du tenant (trois comptes). */
public interface ResumeQuarantaine {

    ResumeQuarantaineVue resume(LocataireId locataire);
}
