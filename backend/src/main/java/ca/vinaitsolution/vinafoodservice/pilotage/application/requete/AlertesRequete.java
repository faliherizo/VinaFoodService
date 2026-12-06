package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Alertes lisibles par l'utilisateur, filtrées et paginées (EF-47). */
public record AlertesRequete(LocataireId locataire, Filtres filtres, Pagination pagination) {

    /** Site, type, gravité et état demandés, tels que saisis (sans état : les alertes actives, nouvelles ou vues). */
    public record Filtres(Optional<UUID> site, Optional<String> type, Optional<String> gravite, Optional<String> etat) {

        public Filtres {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(gravite, "gravite");
            Objects.requireNonNull(etat, "etat");
        }
    }

    public AlertesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(pagination, "pagination");
    }
}
