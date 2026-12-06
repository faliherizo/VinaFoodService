package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Objects;

/** Scénarios enregistrés d'un cycle, paginés (VF-20). */
public record ListerScenariosRequete(LocataireId locataire, CycleId cycle, Pagination pagination) {

    public ListerScenariosRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(pagination, "pagination");
    }
}
