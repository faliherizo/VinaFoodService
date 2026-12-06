package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Portions servies d'un mets à un repas d'un jour, au site (VF-17) : ce que la stratégie des mets appréciés observe. */
public record ServiceObserve(LocalDate jour, TypeRepasId typeRepas, RecetteId recette, BigDecimal servies) {

    public ServiceObserve {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepas, "typeRepas");
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(servies, "servies");
    }
}
