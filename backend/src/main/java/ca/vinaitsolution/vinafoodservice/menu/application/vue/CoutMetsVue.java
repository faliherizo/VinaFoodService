package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Coût par portion d'un mets au site et à la date, tel que le coût de revient le publie, et son intervalle (EF-12). */
public record CoutMetsVue(UUID recetteId, BigDecimal coutParPortion, boolean estPartiel, Optional<String> intervalle) {

    public CoutMetsVue {
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(coutParPortion, "coutParPortion");
        Objects.requireNonNull(intervalle, "intervalle");
    }
}
