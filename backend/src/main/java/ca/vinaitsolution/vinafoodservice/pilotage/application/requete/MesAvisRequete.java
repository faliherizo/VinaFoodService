package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Page de mes avis d'alertes (VF-50). */
public record MesAvisRequete(LocataireId locataire, Acteur lecteur, Pagination pagination) {

    public MesAvisRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(lecteur, "lecteur");
        Objects.requireNonNull(pagination, "pagination");
    }
}
