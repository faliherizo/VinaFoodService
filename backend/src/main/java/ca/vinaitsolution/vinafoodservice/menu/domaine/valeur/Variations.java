package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.List;

/** Hypothèses d'un scénario, dans l'ordre où elles s'appliquent : au plus {@value #MAXIMUM} (ADR 0151). */
public record Variations(List<Variation> liste) {

    public static final int MAXIMUM = 10;
    public static final String TROP_NOMBREUSES = "menu.simulation.variations-trop-nombreuses";
    public static final Variations AUCUNE = new Variations(List.of());

    public Variations {
        liste = List.copyOf(liste);
        if (liste.size() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("variations", TROP_NOMBREUSES);
        }
    }

    /** Remplacements de mets, dans leur ordre : ce qu'un scénario applique au cycle. */
    public List<RemplacementMets> remplacements() {
        return liste.stream().filter(RemplacementMets.class::isInstance).map(RemplacementMets.class::cast).toList();
    }

    /** Un prix varie-t-il ? Il faut alors pouvoir lire les coûts. */
    public boolean varieUnPrix() {
        return liste.stream().anyMatch(VariationPrix.class::isInstance);
    }
}
