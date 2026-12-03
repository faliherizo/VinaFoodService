package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import java.util.List;
import java.util.Objects;

/**
 * Rapport tabulaire déjà traduit, prêt à mettre en forme en PDF accessible (ST-08 bis, ADR 0028) : titre, langue BCP 47 du document,
 * paragraphes d'introduction, en-têtes de colonnes et lignes (autant de cellules que d'en-têtes). {@code pagination} est le modèle du
 * pied de page, « … Page {0} de {1} », dans la langue du document.
 */
public record DocumentPdf(String titre, String langue, List<String> preambule, List<String> entetes, List<List<String>> lignes,
                          String pagination) {

    public DocumentPdf {
        Objects.requireNonNull(titre, "titre");
        Objects.requireNonNull(langue, "langue");
        Objects.requireNonNull(pagination, "pagination");
        preambule = List.copyOf(preambule);
        entetes = List.copyOf(entetes);
        lignes = lignes.stream().map(List::copyOf).toList();
        if (entetes.isEmpty()) {
            throw new IllegalArgumentException("Un document tabulaire compte au moins une colonne");
        }
        int colonnes = entetes.size();
        if (lignes.stream().anyMatch(ligne -> ligne.size() != colonnes)) {
            throw new IllegalArgumentException("Chaque ligne compte " + colonnes + " cellules");
        }
    }
}
