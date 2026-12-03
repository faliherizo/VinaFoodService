package ca.vinaitsolution.vinafoodservice.commun.application.pagination;

import java.util.List;
import java.util.function.Function;

/** Résultat paginé d'une lecture : éléments de la page et total pour la navigation. */
public record Page<T>(List<T> elements, int page, int taille, long total) {

    public Page {
        elements = List.copyOf(elements);
    }

    public long totalPages() {
        return (total + taille - 1) / taille;
    }

    public <R> Page<R> convertir(Function<T, R> conversion) {
        return new Page<>(elements.stream().map(conversion).toList(), page, taille, total);
    }
}
