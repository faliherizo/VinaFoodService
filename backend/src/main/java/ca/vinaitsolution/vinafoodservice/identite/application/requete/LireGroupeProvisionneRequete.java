package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;

/** Groupe provisionné de cet identifiant (SCIM {@code GET /Groups/{id}}). */
public record LireGroupeProvisionneRequete(LocataireId locataire, GroupeProvisionneId groupe) {
}
