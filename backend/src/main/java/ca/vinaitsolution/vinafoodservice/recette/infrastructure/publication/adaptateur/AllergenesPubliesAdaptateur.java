package ca.vinaitsolution.vinafoodservice.recette.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.AllergenesPublies;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.service.AllergenesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergenePublieVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Publication des allergènes calculés (VF-42, ADR 0113, 0170) : compositions actives lues par lots, denrées de leurs ingrédients en
 * une lecture du catalogue, calcul du bottin, libellés du catalogue d'allergènes désigné (un allergène retiré garde son libellé).
 */
@Component
public class AllergenesPubliesAdaptateur implements AllergenesPublies {

    private final CompositionsRecettes compositions;
    private final DenreesRecette denrees;
    private final ReferencesRecette references;

    public AllergenesPubliesAdaptateur(CompositionsRecettes compositions, DenreesRecette denrees, ReferencesRecette references) {
        this.compositions = compositions;
        this.denrees = denrees;
        this.references = references;
    }

    @Override
    public Map<UUID, List<AllergenePublieVue>> desRecettes(LocataireId locataire, Set<UUID> recettes) {
        if (recettes.size() > RECETTES_MAX) {
            throw new IllegalArgumentException("Au plus " + RECETTES_MAX + " recettes par lecture : " + recettes.size());
        }
        if (recettes.isEmpty()) {
            return Map.of();
        }
        List<CompositionRecetteVue> actives = compositions.desRecettes(locataire, recettes);
        Set<UUID> ingredients = actives.stream().flatMap(composition -> composition.lignes().stream())
                .map(LigneCompositionVue::denreeId).collect(Collectors.toSet());
        Map<UUID, DenreeIngredientVue> connues = ingredients.isEmpty() ? Map.of() : denrees.denrees(locataire, ingredients);
        Map<UUID, Map<String, String>> libelles = references.valeurs(locataire, ReferencesRecette.Usage.ALLERGENES).stream()
                .collect(Collectors.toMap(ReferenceRecetteVue::id, ReferenceRecetteVue::libelles, (premier, second) -> premier));
        Map<UUID, List<AllergenePublieVue>> publies = new HashMap<>();
        actives.forEach(composition -> publies.put(composition.id(), AllergenesRecette.calculer(composition.lignes().stream()
                .map(LigneCompositionVue::denreeId).toList(), connues).stream()
                .map(calcule -> new AllergenePublieVue(calcule.allergene().valeur(), libelles.getOrDefault(calcule.allergene().valeur(),
                        Map.of()), calcule.presence().name())).toList()));
        return publies;
    }
}
