package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Portions de base, portion servie facultative et pertes d'une version (EF-04). */
public record Portionnement(Portions portionsBase, Optional<Quantite> portion, Pertes pertes) {

    public Portionnement {
        Objects.requireNonNull(portionsBase, "portionsBase");
        Objects.requireNonNull(portion, "portion");
        Objects.requireNonNull(pertes, "pertes");
    }
}
