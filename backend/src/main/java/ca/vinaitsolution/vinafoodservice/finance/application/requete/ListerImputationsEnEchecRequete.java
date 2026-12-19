package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** File de reprise des imputations d'un tenant (VF-41), filtrée par état (nom d'état, validé par le gestionnaire). */
public record ListerImputationsEnEchecRequete(LocataireId locataire, Optional<String> etat, Pagination pagination) {
}
