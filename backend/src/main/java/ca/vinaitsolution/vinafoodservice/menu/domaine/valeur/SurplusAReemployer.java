package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Surplus du registre de production encore utilisable (EF-48) : son mets, ses portions, son jour et sa date limite. */
public record SurplusAReemployer(UUID id, RecetteId recette, BigDecimal portions, LocalDate jour, LocalDate limite) {

    public SurplusAReemployer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(limite, "limite");
    }
}
