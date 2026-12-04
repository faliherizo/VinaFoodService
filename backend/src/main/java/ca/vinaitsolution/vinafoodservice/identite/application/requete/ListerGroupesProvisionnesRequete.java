package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;

/** Groupes provisionnés, filtrés et paginés (SCIM {@code GET /Groups}). */
public record ListerGroupesProvisionnesRequete(LocataireId locataire, CriteresScim criteres) {
}
