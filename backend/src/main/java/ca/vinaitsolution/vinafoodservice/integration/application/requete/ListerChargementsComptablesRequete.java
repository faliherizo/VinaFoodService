package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Journal des chargements comptables (VF-27). */
public record ListerChargementsComptablesRequete(LocataireId locataire, Pagination pagination) {
}
