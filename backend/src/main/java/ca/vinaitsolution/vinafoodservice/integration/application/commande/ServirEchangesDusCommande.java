package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Passage planifié pour un tenant : tirages de prix échus, puis envois de bons dus. */
public record ServirEchangesDusCommande(LocataireId locataire) {
}
