package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReglageFournisseurVue;

import java.util.Optional;

/** Fournisseur du tenant, actif ou non (console de l'éditeur). */
public interface FournisseurIdentiteLecture {

    Optional<ReglageFournisseurVue> duLocataire(LocataireId locataire);
}
