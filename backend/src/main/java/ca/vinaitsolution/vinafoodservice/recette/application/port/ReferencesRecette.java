package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Référentiels du bottin (couche anticorruption) : valeurs, retirées comprises, du catalogue que le tenant a désigné pour chaque
 * usage ; aucun nom de catalogue n'est connu du logiciel (ADR 0005). Vide sans désignation.
 */
public interface ReferencesRecette {

    /** Usages : types de plat, modes de cuisson et ustensiles du bottin ; unités, allergènes et catégories du catalogue des denrées. */
    enum Usage {
        TYPES_PLAT,
        MODES_CUISSON,
        USTENSILES,
        UNITES,
        ALLERGENES,
        CATEGORIES
    }

    @ReferentielBorne
    List<ReferenceRecetteVue> valeurs(LocataireId locataire, Usage usage);

    /** Identifiants des valeurs en vigueur, seules proposées à la saisie. */
    default Set<UUID> enVigueur(LocataireId locataire, Usage usage) {
        return valeurs(locataire, usage).stream().filter(ReferenceRecetteVue::estEnVigueur).map(ReferenceRecetteVue::id)
                .collect(Collectors.toSet());
    }
}
