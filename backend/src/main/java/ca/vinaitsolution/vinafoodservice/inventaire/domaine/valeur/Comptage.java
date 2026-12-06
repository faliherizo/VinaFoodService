package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Compte d'une denrée dans l'unité principale, confirmé ou non (écart hors seuil non confirmé), son auteur et son instant. */
public record Comptage(BigDecimal quantite, boolean estConfirme, Acteur par, Instant le) {

    public Comptage {
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
