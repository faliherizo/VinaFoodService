package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.BottinTropVaste;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Recettes actives à chiffrer, triées par nom (couche anticorruption vers le bottin). */
public interface CompositionsCout {

    /** Pages parcourues au plus par {@link #desRecettes} : {@value} pages de 100, soit 10 000 recettes actives. */
    int PAGES_MAX = 100;

    Page<CompositionVue> actives(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination);

    /**
     * Compositions actives de ces recettes (VF-08), dans l'ordre du bottin ; une recette sans version active n'est pas rendue. Le
     * bottin publié ne se lit que par pages : elles sont parcourues jusqu'à trouver toutes les recettes, sans dépasser
     * {@link #PAGES_MAX} pages.
     *
     * @throws BottinTropVaste si des recettes restent à trouver au-delà de la borne
     */
    default List<CompositionVue> desRecettes(LocataireId locataire, Set<UUID> recettes) {
        List<CompositionVue> trouvees = new ArrayList<>();
        int page = 1;
        long pages = 1;
        while (trouvees.size() < recettes.size() && page <= pages) {
            if (page > PAGES_MAX) {
                throw new BottinTropVaste();
            }
            Page<CompositionVue> lue = actives(locataire, Optional.empty(), new Pagination(page, Pagination.TAILLE_MAXIMALE));
            lue.elements().stream().filter(composition -> recettes.contains(composition.recetteId())).forEach(trouvees::add);
            pages = lue.totalPages();
            page++;
        }
        return List.copyOf(trouvees);
    }
}
