package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;

/** Lecture des relevés des licences d'un tenant, dans sa portée (RLS) : les plus récents d'abord, bornes incluses (ADR 0114). */
public interface ReleveLicencesLecture {

    Page<ReleveLicencesVue> releves(LocataireId locataire, IntervalleReleves intervalle, Pagination pagination);
}
