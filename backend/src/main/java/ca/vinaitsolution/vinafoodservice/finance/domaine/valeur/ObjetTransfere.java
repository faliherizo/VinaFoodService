package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Ce qu'une ligne transfère : une denrée (avec son unité principale) ou un mets (en portions, sans unité). Le nom est retenu tel
 * qu'à l'envoi.
 */
public record ObjetTransfere(UUID id, String nom, Optional<UUID> uniteId) {

    public ObjetTransfere {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(uniteId, "uniteId");
    }
}
