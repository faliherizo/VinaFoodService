package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Calage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;

import java.util.Collection;

/**
 * Stratégie de calage du cycle sur les cédules (EF-17, EM-8) : un travailleur ne revoit pas le même menu pendant son séjour si
 * le cycle dure au moins autant que le séjour le plus long des contingents du site. La stratégie décide de la durée proposée et
 * publie le code de sa règle avec la proposition (ADR 0104) ; elle est injectée, jamais instanciée par l'application.
 */
public interface PolitiqueCalage {

    /** Code stable de la règle de proposition, publié comme facteur de la recommandation. */
    String regle();

    /** Séjour le plus long et durée proposée, pour ces séjours (jours présents des cédules en vigueur). */
    Calage evaluer(Collection<Integer> sejours);

    /** Vrai si la durée couvre le séjour le plus long, ou s'il n'y a aucun séjour (invariant commun à toute stratégie). */
    default boolean estCale(DureeCycle duree, Collection<Integer> sejours) {
        return sejours.stream().allMatch(sejour -> duree.jours() >= sejour);
    }
}
