package ca.vinaitsolution.vinafoodservice.production.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Denrées dont le nom ou le code contient le texte (2 à 100 caractères). */
public record RechercherDenreesRequete(LocataireId locataire, String texte) {
}
