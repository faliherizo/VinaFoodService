package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Denrées actives proposables dont le nom ou le code contient le texte. */
public record RechercherDenreesTraiteurRequete(LocataireId locataire, String texte) {
}
