package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Gabarit d'un mets (VF-89, EF-02) : version active et composantes substituables, chaque denrée nommée (nom nul si le catalogue ne
 * la connaît plus). Ni quantité ni prix.
 */
public record GabaritMetsReponse(UUID recetteId, int version, List<Composante> composantes) {

    /** Composante substituable : rang d'ingrédient, denrée prévue et substituts déclarés. */
    public record Composante(int rang, Denree prevue, List<Denree> substituts) {
    }

    /** Denrée et son nom. */
    public record Denree(UUID id, String nom) {
    }
}
