package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le bottin (VF-89, EF-02, EF-11, ADR 0204) : les variantes <strong>servies</strong> par un menu, relues sur la
 * <strong>version active</strong> de chaque recette. Comme {@link CompositionsRecettes}, il ne publie que des versions actives (jamais un
 * brouillon) et n'applique aucune portée d'utilisateur : le lecteur vérifie la sienne. Lectures groupées : les versions actives par
 * lots, les denrées en une lecture ; l'appelant borne sa demande à {@value #DEMANDES_MAX} éléments.
 */
public interface VariantesServies {

    /** Recettes ou variantes lues au plus par appel (même borne que les mets d'un cycle). */
    int DEMANDES_MAX = 500;

    /**
     * Gabarits parmi ces recettes : pour chaque recette dont la version active a au moins une composante substituable, ses
     * composantes substituables (rang, denrée prévue, substituts), chaque denrée nommée par le catalogue. Une recette inconnue, d'un
     * autre tenant, sans version active ou qui n'est pas un gabarit est absente.
     */
    Map<UUID, GabaritActifVue> gabarits(LocataireId locataire, Set<UUID> recettes);

    /**
     * Pour chaque demande, dans l'ordre : la composition effective de la version active (domaine, {@code ContenuVersion.substituer}),
     * ou l'état {@code NON_PREVUE} (un rang ou une denrée que la version active ne déclare pas) ou {@code SANS_VERSION_ACTIVE}.
     */
    List<VarianteServieVue> variantes(LocataireId locataire, List<Demande> demandes);

    /** Recette et denrée retenue par rang d'ingrédient (à partir de 1 ; aucun choix : la composition prévue). */
    record Demande(UUID recette, Map<Integer, UUID> choix) {

        public Demande {
            Objects.requireNonNull(recette, "recette");
            choix = Map.copyOf(choix);
        }
    }
}
