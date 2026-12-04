package ca.vinaitsolution.vinafoodservice.tarification.application.critere;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.Optional;
import java.util.Set;

/**
 * Filtres de la liste des listes de prix : un fournisseur, « en quarantaine » (listes en examen ou rejetées), et les fournisseurs
 * visibles du périmètre de l'utilisateur (vide : tous ; un ensemble vide : aucun, ADR 0139).
 */
public record CriteresListesPrix(Optional<FournisseurId> fournisseur, boolean quarantaine, Optional<Set<FournisseurId>> visibles) {

    public CriteresListesPrix {
        visibles = visibles.map(Set::copyOf);
    }

    /** Filtres d'un utilisateur qui voit tout le tenant. */
    public CriteresListesPrix(Optional<FournisseurId> fournisseur, boolean quarantaine) {
        this(fournisseur, quarantaine, Optional.empty());
    }

    /** Aucune liste ne peut correspondre : le périmètre ne voit aucun fournisseur. */
    public boolean estVide() {
        return visibles.filter(Set::isEmpty).isPresent();
    }
}
