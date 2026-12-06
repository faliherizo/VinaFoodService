package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

/** Objets internes qu'un code de cette nature peut désigner : sites ou fournisseurs (VF-27). */
public record ListerObjetsInternesRequete(LocataireId locataire, TypeCorrespondance type) {
}
