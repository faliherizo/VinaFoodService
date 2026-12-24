package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Gabarit d'un mets vu du menu (VF-89, EF-02) : la version active et ses composantes substituables — rang, denrée prévue et
 * substituts, chacun nommé (nom absent si le catalogue ne la connaît plus). Ni quantité ni prix.
 */
public record GabaritMetsVue(UUID recetteId, int version, List<Composante> composantes) {

    /** Composante substituable. */
    public record Composante(int rang, Denree prevue, List<Denree> substituts) {

        public Composante {
            Objects.requireNonNull(prevue, "prevue");
            substituts = List.copyOf(substituts);
        }
    }

    /** Denrée et son nom. */
    public record Denree(UUID id, Optional<String> nom) {

        public Denree {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    public GabaritMetsVue {
        Objects.requireNonNull(recetteId, "recetteId");
        composantes = List.copyOf(composantes);
    }
}
