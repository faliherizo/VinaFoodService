package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteServieLueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Recettes actives à chiffrer, triées par nom (couche anticorruption vers le bottin). */
public interface CompositionsCout {

    Page<CompositionVue> actives(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination);

    /**
     * Compositions actives de ces recettes (VF-08 ; au plus les 500 recettes d'une demande de coût), lues par leurs identifiants et
     * triées par nom puis identifiant ; une recette inconnue, d'un autre tenant ou sans version active n'est pas rendue.
     */
    List<CompositionVue> desRecettes(LocataireId locataire, Set<UUID> recettes);

    /**
     * Composition effective d'une version quand des composantes substituables sont choisies (VF-88, EF-02) : la même que celle dont le
     * bottin calcule quantités, allergènes et valeur nutritive. Vide si la recette ou la version est inconnue ou d'un autre tenant.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code substitution} si un choix n'est
     *         pas prévu par la version
     */
    Optional<CompositionVue> variante(LocataireId locataire, Variante variante);

    /**
     * Variantes servies par un menu (VF-89), relues sur la version active de chaque recette, dans l'ordre des demandes (au plus 500) :
     * la composition effective, ou pourquoi elle manque ({@link VarianteServieLueVue.Etat}).
     */
    List<VarianteServieLueVue> variantesServies(LocataireId locataire, List<VarianteServie> variantes);

    /** Recette et denrée retenue par rang d'ingrédient, appliquées à la version active (aucun choix : la composition prévue). */
    record VarianteServie(UUID recette, Map<Integer, UUID> choix) {

        public VarianteServie {
            Objects.requireNonNull(recette, "recette");
            choix = Map.copyOf(choix);
        }
    }

    /** Recette, numéro de version et denrée retenue par rang d'ingrédient (à partir de 1 ; aucun choix : la composition prévue). */
    record Variante(UUID recette, int numero, Map<Integer, UUID> choix) {

        public Variante {
            Objects.requireNonNull(recette, "recette");
            choix = Map.copyOf(choix);
        }
    }
}
