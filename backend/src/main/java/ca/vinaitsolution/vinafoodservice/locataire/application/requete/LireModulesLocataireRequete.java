package ca.vinaitsolution.vinafoodservice.locataire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Modules d'un tenant et leur état (MT-10 a, CA-1). */
public record LireModulesLocataireRequete(LocataireId locataire) {
}
