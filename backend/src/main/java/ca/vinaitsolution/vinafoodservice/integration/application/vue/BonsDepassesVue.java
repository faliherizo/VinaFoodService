package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;

import java.util.Objects;
import java.util.UUID;

/**
 * Bons dépassés d'une commande (VF-92) : ceux dont l'avenant précède {@code jusqua} (exclu), au plus {@link EnvoisBons#TOUS} ; pour
 * une commande annulée, le dernier avenant + 1. Types neutres.
 */
public record BonsDepassesVue(UUID commande, int jusqua) {

    public BonsDepassesVue {
        Objects.requireNonNull(commande, "commande");
        if (jusqua < 0 || jusqua > EnvoisBons.TOUS) {
            throw new IllegalArgumentException("Avenant hors bornes");
        }
    }
}
