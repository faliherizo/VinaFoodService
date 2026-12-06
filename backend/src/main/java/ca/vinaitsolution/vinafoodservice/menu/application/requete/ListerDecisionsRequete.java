package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Objects;

/** Décisions enregistrées sur les recommandations d'un cycle, paginées. */
public record ListerDecisionsRequete(LocataireId locataire, CycleId cycle, Pagination pagination) {

    public ListerDecisionsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(pagination, "pagination");
    }
}
