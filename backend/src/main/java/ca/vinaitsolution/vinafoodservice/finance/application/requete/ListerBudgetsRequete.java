package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Liste paginée des budgets : exercice, site et état facultatifs. */
public record ListerBudgetsRequete(LocataireId locataire, Filtre filtre, Pagination pagination) {

    /** Exercice, site et état. */
    public record Filtre(Optional<Integer> exercice, Optional<UUID> site, Optional<String> etat) {
    }
}
