package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/** Taux de change du tenant, filtrés par devise (code ISO 4217), paginés. */
public record ListerTauxChangeRequete(LocataireId locataire, Optional<String> devise, Pagination pagination) {

    public ListerTauxChangeRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(devise, "devise");
        Objects.requireNonNull(pagination, "pagination");
    }
}
