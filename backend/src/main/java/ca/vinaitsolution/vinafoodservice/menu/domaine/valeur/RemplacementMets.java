package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Remplacer un mets par un autre (une proposition de VF-19, par exemple) : dans un repas du cycle, ou, sans repas, dans chaque repas
 * de la période qui le sert. Sans effet sur un repas qui ne le sert pas ou qui sert déjà le mets proposé.
 */
public record RemplacementMets(Optional<RepasDuCycle> repas, RecetteId remplace, RecetteId propose) implements Variation {

    public static final String NATURE = "remplacement";
    public static final String IDENTIQUES = "menu.simulation.remplacement-identique";

    public RemplacementMets {
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(remplace, "remplace");
        Objects.requireNonNull(propose, "propose");
        if (remplace.equals(propose)) {
            throw ValidationEchouee.surLeChamp("proposeId", IDENTIQUES);
        }
    }

    @Override
    public String nature() {
        return NATURE;
    }

    /** Le remplacement vaut-il pour ce repas ? */
    public boolean vise(RepasDuCycle candidat) {
        return repas.map(candidat::equals).orElse(true);
    }

    /** Les choix du repas, le mets remplacé à son rang ; inchangés s'il est absent ou si le mets proposé y est déjà. */
    public List<RecetteId> appliquer(List<RecetteId> choix) {
        if (!choix.contains(remplace) || choix.contains(propose)) {
            return choix;
        }
        return choix.stream().map(mets -> mets.equals(remplace) ? propose : mets).toList();
    }
}
