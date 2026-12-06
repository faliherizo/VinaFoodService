package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Passage planifié des échanges comptables d'un tenant (VF-27) : chargements échus, puis envois dus. */
public record ServirEchangesComptablesDusCommande(LocataireId locataire) {
}
