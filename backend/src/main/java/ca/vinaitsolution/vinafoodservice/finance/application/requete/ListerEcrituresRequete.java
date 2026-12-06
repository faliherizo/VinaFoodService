package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Journal paginé d'un exercice (par défaut le courant) : site et nature facultatifs. */
public record ListerEcrituresRequete(LocataireId locataire, Filtre filtre, Pagination pagination) {

    /** Exercice, site et nature. */
    public record Filtre(Optional<Integer> exercice, Optional<UUID> site, Optional<String> nature) {
    }
}
