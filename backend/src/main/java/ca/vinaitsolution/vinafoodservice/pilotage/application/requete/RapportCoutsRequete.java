package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Rapport de coûts demandé (EF-13 à EF-16) : paramètres, page des lignes et langue des libellés (fr-CA ou en-CA). */
public record RapportCoutsRequete(LocataireId locataire, ParametresRapportRequete parametres, Pagination pagination, String langue) {

    public RapportCoutsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(pagination, "pagination");
        Objects.requireNonNull(langue, "langue");
    }
}
