package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant du tenant (organisation cliente) : porté par toute donnée métier et reçu par chaque port de données. */
public record LocataireId(UUID valeur) {

    public LocataireId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
