package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Objet d'une perte : un mets ou une denrée, son nom au moment de l'écriture (historique lisible même si le bottin change) et
 * l'unité de sa quantité — aucune pour un mets (des portions), l'unité principale pour une denrée.
 */
public record ObjetPerte(NatureObjetPerte nature, UUID id, String nom, Optional<UniteId> unite) {

    public ObjetPerte {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unite, "unite");
        if (nature == NatureObjetPerte.METS == unite.isPresent()) {
            throw new IllegalArgumentException("Un mets se perd en portions, une denrée dans son unité");
        }
    }

    public static ObjetPerte mets(RecetteId recette, String nom) {
        return new ObjetPerte(NatureObjetPerte.METS, recette.valeur(), nom, Optional.empty());
    }

    public static ObjetPerte denree(UUID denree, String nom, UniteId unite) {
        return new ObjetPerte(NatureObjetPerte.DENREE, denree, nom, Optional.of(unite));
    }

    /** Le mets perdu, s'il s'agit d'un mets. */
    public Optional<RecetteId> recette() {
        return nature == NatureObjetPerte.METS ? Optional.of(new RecetteId(id)) : Optional.empty();
    }
}
