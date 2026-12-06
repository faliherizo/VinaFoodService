package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;

import java.util.List;

/** Page d'une liste déjà bornée (positions, lignes, bilan : ≤ 6 000 denrées), triée en mémoire par nom de denrée. */
public final class PaginationMemoire {

    private PaginationMemoire() {
    }

    public static <T> Page<T> page(List<T> tous, Pagination pagination) {
        int debut = (int) Math.min(pagination.decalage(), tous.size());
        int fin = Math.min(debut + pagination.taille(), tous.size());
        return new Page<>(tous.subList(debut, fin), pagination.page(), pagination.taille(), tous.size());
    }
}
