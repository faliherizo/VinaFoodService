package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Retour d'un cycle soumis pour correction (ADR 0120, VF-90) : un commentaire général, des commentaires par cellule (repas d'un jour
 * du cycle), ou les deux ; au moins l'un des deux, au plus {@value #CELLULES_MAX} cellules commentées.
 */
public record Retour(Optional<Commentaire> general, Map<RepasDuCycle, Commentaire> cellules) {

    public static final int CELLULES_MAX = 100;
    public static final String TROP_DE_CELLULES = "menu.retour.cellules-trop-nombreuses";

    public Retour {
        Objects.requireNonNull(general, "general");
        cellules = Map.copyOf(cellules);
        if (cellules.size() > CELLULES_MAX) {
            throw ValidationEchouee.surLeChamp("commentaires", TROP_DE_CELLULES);
        }
        if (general.isEmpty() && cellules.isEmpty()) {
            throw ValidationEchouee.surLeChamp("commentaire", Commentaire.INVALIDE);
        }
    }

    /** Retour avec un seul commentaire général. */
    public static Retour general(Commentaire commentaire) {
        return new Retour(Optional.of(commentaire), Map.of());
    }
}
