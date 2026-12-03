package ca.vinaitsolution.vinafoodservice.retention.application.vue;

import java.util.List;
import java.util.Map;

/** Durées actives et d'archivage fixées par catégorie, catégories proposées, bornes de la durée d'archivage. */
public record DureesVue(Map<String, Integer> durees, Map<String, Integer> archivages, List<CategorieVue> categories,
                        CategorieVue.Bornes archivage) {

    public DureesVue {
        durees = Map.copyOf(durees);
        archivages = Map.copyOf(archivages);
        categories = List.copyOf(categories);
    }
}
