package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Canal d'envoi réglé pour un fournisseur ; vide s'il n'a jamais été réglé. */
public interface CanalFournisseurLecture {

    Optional<CanalVue> canal(LocataireId locataire, FournisseurId fournisseur);
}
