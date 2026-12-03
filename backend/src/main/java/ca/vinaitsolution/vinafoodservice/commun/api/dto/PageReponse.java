package ca.vinaitsolution.vinafoodservice.commun.api.dto;

import java.util.List;

/** Forme commune des collections paginées (normes §5) : {@code {elements, page, taille, total, totalPages}}. */
public record PageReponse<T>(List<T> elements, int page, int taille, long total, long totalPages) {

    public PageReponse {
        elements = List.copyOf(elements);
    }
}
