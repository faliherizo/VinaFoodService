package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Anomalies lisibles par l'utilisateur, filtrées et paginées (EF-63). */
public record AnomaliesRequete(LocataireId locataire, Filtres filtres, Pagination pagination) {

    /** Site, type, état (sans état : les anomalies ouvertes) et premier jour examiné (sans jour : les 14 derniers jours). */
    public record Filtres(Optional<UUID> site, Optional<String> type, Optional<String> etat, Optional<LocalDate> depuis) {

        public Filtres {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(depuis, "depuis");
        }
    }

    public AnomaliesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(pagination, "pagination");
    }
}
