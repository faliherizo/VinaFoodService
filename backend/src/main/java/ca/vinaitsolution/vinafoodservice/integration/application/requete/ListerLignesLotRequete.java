package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;

import java.util.Optional;

/** Lignes d'un lot (son rapport), dans l'ordre du fichier, filtrées par statut. */
public record ListerLignesLotRequete(LocataireId locataire, LotRepriseId lot, Optional<StatutLigneReprise> statut,
                                     Pagination pagination) {
}
