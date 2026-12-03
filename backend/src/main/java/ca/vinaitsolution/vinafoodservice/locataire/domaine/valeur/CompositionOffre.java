package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Collections;
import java.util.Set;

/** Modules d'une offre (MT-10 b) : inclus dans l'abonnement, ou optionnels activables en sus. Un module n'est jamais les deux. */
public record CompositionOffre(Set<CodeModule> inclus, Set<CodeModule> optionnels) {

    static final String EN_DOUBLE = "locataire.offre.module-en-double";

    public CompositionOffre {
        inclus = Set.copyOf(inclus);
        optionnels = Set.copyOf(optionnels);
        if (!Collections.disjoint(inclus, optionnels)) {
            throw ValidationEchouee.surLeChamp("modulesOptionnels", EN_DOUBLE);
        }
    }

    /** Vrai si l'offre permet d'activer ce module (hors socle, que la politique d'activation accorde toujours). */
    public boolean permet(CodeModule module) {
        return inclus.contains(module) || optionnels.contains(module);
    }
}
