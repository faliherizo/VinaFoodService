package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Gabarit tel que la version active le déclare (VF-89, EF-02) : numéro de version et composantes substituables, dans l'ordre des
 * rangs ; chaque denrée est nommée par le catalogue (nom absent s'il ne la connaît plus). Ni quantité ni prix.
 */
public record GabaritActifVue(UUID recetteId, int version, List<Composante> composantes) {

    /** Composante substituable : son rang, la denrée prévue et ses substituts déclarés. */
    public record Composante(int rang, Denree prevue, List<Denree> substituts) {

        public Composante {
            Objects.requireNonNull(prevue, "prevue");
            substituts = List.copyOf(substituts);
        }
    }

    /** Denrée et son nom au catalogue. */
    public record Denree(UUID id, Optional<String> nom) {

        public Denree {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    public GabaritActifVue {
        Objects.requireNonNull(recetteId, "recetteId");
        composantes = List.copyOf(composantes);
    }
}
