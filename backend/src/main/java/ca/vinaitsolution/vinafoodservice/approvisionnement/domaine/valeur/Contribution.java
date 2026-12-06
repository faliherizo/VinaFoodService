package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Facteur d'un besoin (ADR 0104) : une recette servie, ses portions prévues sur la période et la quantité de la denrée qu'elle demande. */
public record Contribution(RecetteId recette, BigDecimal portions, BigDecimal quantite) {

    public Contribution {
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(quantite, "quantite");
    }

    public Contribution ajouter(BigDecimal autresPortions, BigDecimal autreQuantite) {
        return new Contribution(recette, portions.add(autresPortions), quantite.add(autreQuantite));
    }
}
