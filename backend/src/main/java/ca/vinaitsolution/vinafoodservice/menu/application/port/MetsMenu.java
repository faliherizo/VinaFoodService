package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.BottinMetsTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Mets du bottin vus du menu (couche anticorruption) : recettes ayant une version active, par nom. */
public interface MetsMenu {

    /** Pages parcourues au plus par {@link #actifs} : {@value} pages de 100, soit 10 000 mets actifs. */
    int PAGES_MAX = 100;

    Page<MetsVue> mets(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination);

    /**
     * Mets actifs parmi ceux demandés ; un mets absent du résultat n'a plus de version active. Le bottin publié ne se lit que par
     * pages : elles sont parcourues jusqu'à trouver tous les mets, sans dépasser {@link #PAGES_MAX} pages.
     *
     * @throws BottinMetsTropVaste si des mets restent à trouver au-delà de la borne
     */
    default Map<RecetteId, MetsVue> actifs(LocataireId locataire, Set<RecetteId> recettes) {
        Map<RecetteId, MetsVue> trouves = new HashMap<>();
        int page = 1;
        long pages = 1;
        while (trouves.size() < recettes.size() && page <= pages) {
            if (page > PAGES_MAX) {
                throw new BottinMetsTropVaste();
            }
            Page<MetsVue> lue = mets(locataire, Optional.empty(), new Pagination(page, Pagination.TAILLE_MAXIMALE));
            lue.elements().stream().filter(mets -> recettes.contains(new RecetteId(mets.id())))
                    .forEach(mets -> trouves.put(new RecetteId(mets.id()), mets));
            pages = lue.totalPages();
            page++;
        }
        return Map.copyOf(trouves);
    }
}
