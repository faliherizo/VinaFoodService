package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Doublure du port des catalogues du référentiel, voisin de la configuration (formulaires). */
public final class VoisinsFixes implements ValeursCatalogue {

    private final Map<String, List<ValeurCatalogueVue>> valeurs = new HashMap<>();
    private final List<CatalogueVue> catalogues = new ArrayList<>();

    public UUID catalogue(String code) {
        UUID id = UUID.randomUUID();
        catalogues.add(new CatalogueVue(id, code, Map.of("fr-CA", code), 0));
        valeurs.put(id.toString(), new ArrayList<>());
        return id;
    }

    public void valeur(UUID catalogue, UUID valeur, boolean enVigueur) {
        valeurs.get(catalogue.toString()).add(new ValeurCatalogueVue(valeur, catalogue, "V", Map.of("fr-CA", "V"), 1,
                LocalDate.parse("2020-01-01"), Optional.empty(), enVigueur, false));
    }

    @Override
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        return List.copyOf(catalogues);
    }

    @Override
    public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
        return catalogues.stream().filter(catalogue -> catalogue.id().toString().equals(catalogueId)).findFirst();
    }

    @Override
    public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
        return List.copyOf(valeurs.getOrDefault(catalogueId, List.of()));
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource,
                                                 String codeSource) {
        return Optional.empty();
    }
}
