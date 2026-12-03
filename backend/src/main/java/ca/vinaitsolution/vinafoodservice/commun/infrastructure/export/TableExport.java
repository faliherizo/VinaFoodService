package ca.vinaitsolution.vinafoodservice.commun.infrastructure.export;

import java.util.List;
import java.util.Objects;

/**
 * Tableau à exporter (EF-06), commun aux rapports (VM-15) et à l'antibiogramme cumulé (VM-14) : titre (nom de la feuille), contexte
 * (période, périmètre, version des paramètres… : paires libellé–valeur déjà traduites), en-têtes et lignes.
 */
public record TableExport(String titre, Contexte contexte, List<String> entetes, List<List<CelluleExport>> lignes) {

    /** Ce qui situe le tableau : titre de sa section et paires libellé–valeur ; vide, rien n'est écrit. */
    public record Contexte(String titre, List<List<String>> lignes) {

        public static final Contexte AUCUN = new Contexte("", List.of());

        public Contexte {
            Objects.requireNonNull(titre, "titre");
            lignes = lignes.stream().map(List::copyOf).toList();
        }

        public boolean estVide() {
            return lignes.isEmpty();
        }
    }

    public TableExport {
        Objects.requireNonNull(titre, "titre");
        Objects.requireNonNull(contexte, "contexte");
        entetes = List.copyOf(entetes);
        lignes = lignes.stream().map(List::copyOf).toList();
    }
}
