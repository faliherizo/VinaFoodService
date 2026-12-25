package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Doublure des denrées vues du bottin qui ne sert que leurs noms (port publié des variantes servies, VF-89) ; compte ses lectures. */
public final class DenreesNommees implements DenreesRecette {

    private final Map<UUID, DenreeIngredientVue> connues = new HashMap<>();
    private int lectures;

    /** Fait connaître une denrée par son nom. */
    public DenreesNommees nommer(UUID denree, String nom) {
        connues.put(denree, new DenreeIngredientVue(denree, "D-" + nom, nom, true, UUID.randomUUID(), RecetteFabrique.KG.valeur(),
                Map.of(), Map.of()));
        return this;
    }

    public int lectures() {
        return lectures;
    }

    @Override
    public Map<UUID, DenreeIngredientVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
        lectures++;
        Map<UUID, DenreeIngredientVue> lues = new HashMap<>();
        identifiants.stream().filter(connues::containsKey).forEach(denree -> lues.put(denree, connues.get(denree)));
        return lues;
    }

    @Override
    public Map<UUID, DenreeNutritive> denreesNutritives(LocataireId locataire, Set<UUID> identifiants) {
        return Map.of();
    }

    @Override
    public Set<UUID> contenantAllergene(LocataireId locataire, AllergeneId allergene) {
        return Set.of();
    }

    @Override
    public List<DenreeIngredientVue> rechercher(LocataireId locataire, String texte) {
        return List.of();
    }
}
