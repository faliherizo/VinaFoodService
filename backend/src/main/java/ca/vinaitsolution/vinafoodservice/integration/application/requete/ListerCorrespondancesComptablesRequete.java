package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.util.Optional;

/** Correspondances du tenant, d'une nature ou de toutes (VF-27). */
public record ListerCorrespondancesComptablesRequete(LocataireId locataire, Optional<TypeCorrespondance> type, Pagination pagination) {
}
