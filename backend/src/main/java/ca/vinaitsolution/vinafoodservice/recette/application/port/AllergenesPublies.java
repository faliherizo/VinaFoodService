package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergenePublieVue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le bottin (VF-42, ADR 0170) : les allergènes calculés de la version <strong>active</strong> des recettes (ADR 0113 :
 * union des allergènes des denrées de ses ingrédients, {@code CONTIENT} l'emportant sur {@code TRACES}), avec les libellés du
 * catalogue d'allergènes désigné par le tenant. Une recette sans version active est absente ; une recette sans allergène est rendue
 * avec une liste vide. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface AllergenesPublies {

    /** Recettes lues au plus par appel. */
    int RECETTES_MAX = 500;

    /** Allergènes de ces recettes (au plus {@value #RECETTES_MAX}), par recette, dans l'ordre du calcul (contient, puis traces). */
    Map<UUID, List<AllergenePublieVue>> desRecettes(LocataireId locataire, Set<UUID> recettes);
}
