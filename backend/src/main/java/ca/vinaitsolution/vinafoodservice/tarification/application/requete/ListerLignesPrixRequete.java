package ca.vinaitsolution.vinafoodservice.tarification.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;

import java.util.Optional;

/** Lignes d'une liste de prix par page, filtrées par statut (nom de la valeur du domaine). */
public record ListerLignesPrixRequete(LocataireId locataire, ListePrixId liste, Optional<String> statut, Pagination pagination) {
}
