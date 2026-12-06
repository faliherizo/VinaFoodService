package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/** Synthèse de l'inventaire d'un site. */
public record SyntheseSiteRequete(LocataireId locataire, SiteId site) {
}
