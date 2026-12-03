package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;

/** Port publié à la détection d'accès anormal (ST-12 a) : activité d'un acteur, d'une nature de consultation, depuis un instant. */
public interface ActiviteConsultations {

    ActiviteActeurVue activite(LocataireId locataire, String acteur, String nature, Instant depuis);
}
