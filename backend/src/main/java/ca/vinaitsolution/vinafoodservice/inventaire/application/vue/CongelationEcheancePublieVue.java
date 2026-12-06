package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Inscription du registre de congélation publiée aux alertes (VF-14) : produit et son nom figé, date limite, quantité restante au
 * congélateur et son unité (vide : portions d'un surplus).
 */
public record CongelationEcheancePublieVue(UUID id, String nom, LocalDate utiliserAuPlusTard, BigDecimal restante,
                                          Optional<UUID> uniteId) {

    public CongelationEcheancePublieVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(utiliserAuPlusTard, "utiliserAuPlusTard");
        Objects.requireNonNull(restante, "restante");
        Objects.requireNonNull(uniteId, "uniteId");
    }
}
