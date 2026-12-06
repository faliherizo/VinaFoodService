package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Portions servies d'un mets à un repas d'un jour, vues de la prévision (VF-17). */
public record PortionServieVue(LocalDate jour, TypeRepasId typeRepas, RecetteId recette, BigDecimal servies) {

    public PortionServieVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepas, "typeRepas");
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(servies, "servies");
    }
}
