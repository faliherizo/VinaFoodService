package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/** Un repas d'un type, un jour donné : clé des présences prévues. */
public record RepasDate(LocalDate jour, TypeRepasId type) {

    public RepasDate {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(type, "type");
    }
}
