package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Stratégie du coût par convive retenue par le tenant et stratégies offertes (VF-89). */
public record LireParametresCoutRequete(LocataireId locataire) {
}
