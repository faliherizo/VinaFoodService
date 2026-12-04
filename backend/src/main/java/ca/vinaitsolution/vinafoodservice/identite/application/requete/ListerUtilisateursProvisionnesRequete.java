package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;

/** Comptes provisionnés, filtrés et paginés (SCIM {@code GET /Users}). */
public record ListerUtilisateursProvisionnesRequete(LocataireId locataire, CriteresScim criteres) {
}
