package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;

import java.util.Optional;

/** Envois de bons par API, d'un état ou de tous. */
public record ListerEnvoisBonsRequete(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination) {
}
