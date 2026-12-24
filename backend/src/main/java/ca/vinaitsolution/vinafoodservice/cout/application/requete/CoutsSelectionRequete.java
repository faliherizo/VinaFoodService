package ca.vinaitsolution.vinafoodservice.cout.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Coûts des recettes nommées — celles d'une page du bottin (VF-88, EF-08) — à un site et à une date des prix (le jour de l'horloge si
 * absente) : de 1 à {@value #RECETTES_MAX} recettes, la taille maximale d'une page.
 */
public record CoutsSelectionRequete(LocataireId locataire, SiteId site, Optional<LocalDate> jour, Set<UUID> recettes) {

    public static final int RECETTES_MAX = Pagination.TAILLE_MAXIMALE;
    public static final String SELECTION_INVALIDE = "cout.recettes.selection-invalide";

    /** @throws ValidationEchouee sur {@code recetteId} sans recette ou au-delà de {@value #RECETTES_MAX} : refus, jamais une troncature */
    public CoutsSelectionRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
        recettes = Set.copyOf(recettes);
        if (recettes.isEmpty() || recettes.size() > RECETTES_MAX) {
            throw ValidationEchouee.surLeChamp("recetteId", SELECTION_INVALIDE);
        }
    }
}
