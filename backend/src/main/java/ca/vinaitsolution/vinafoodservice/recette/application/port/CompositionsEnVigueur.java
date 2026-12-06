package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le bottin (VF-24) : la composition prévue de la version <strong>en vigueur à un instant</strong> — activée avant
 * lui et pas encore remplacée —, pour attribuer une variation de coût à la composition des recettes (ADR 0128). Une recette sans
 * version en vigueur à cet instant n'est pas rendue.
 */
public interface CompositionsEnVigueur {

    /** Recettes lues au plus par appel : l'appelant découpe sa demande. */
    int RECETTES_MAX = 500;

    /**
     * Compositions des versions de ces recettes (au plus {@value #RECETTES_MAX}) en vigueur à l'instant, triées par nom normalisé
     * puis identifiant ; une recette inconnue, d'un autre tenant ou sans version en vigueur est absente.
     */
    List<CompositionRecetteVue> aLInstant(LocataireId locataire, Set<UUID> recettes, Instant instant);
}
