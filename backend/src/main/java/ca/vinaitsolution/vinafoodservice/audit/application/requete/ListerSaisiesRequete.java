package ca.vinaitsolution.vinafoodservice.audit.application.requete;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Page du journal des saisies, selon les filtres saisis (EF-62). */
public record ListerSaisiesRequete(LocataireId locataire, CriteresSaisies criteres, Pagination pagination) {

    public ListerSaisiesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(criteres, "criteres");
        Objects.requireNonNull(pagination, "pagination");
    }
}
