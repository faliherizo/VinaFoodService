package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Liste de prix tirée de l'API d'un fournisseur (EF-09) : date d'entrée en vigueur et prix publiés. */
public record ListePrixTireeVue(LocalDate enVigueurLe, List<PrixTireVue> prix) {

    public ListePrixTireeVue {
        Objects.requireNonNull(enVigueurLe, "enVigueurLe");
        prix = List.copyOf(prix);
    }
}
