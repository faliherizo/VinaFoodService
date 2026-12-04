package ca.vinaitsolution.vinafoodservice.catalogue.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Page de denrées, filtres tels que reçus (recherche, catégorie, allergène, denrées retirées comprises ou non). */
public record ListerDenreesRequete(LocataireId locataire, Optional<String> recherche, Filtres filtres, Pagination pagination) {

    public record Filtres(Optional<UUID> categorie, Optional<UUID> allergene, boolean inclureRetirees) {
    }
}
