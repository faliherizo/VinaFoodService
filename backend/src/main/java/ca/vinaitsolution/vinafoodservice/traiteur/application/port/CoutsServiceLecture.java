package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Optional;

/** Projection du coût de revient d'un service servi (ADR 0176) ; vide si la demande n'a pas été chiffrée. */
public interface CoutsServiceLecture {

    Optional<CoutServiceVue> du(LocataireId locataire, DemandeId demande);
}
