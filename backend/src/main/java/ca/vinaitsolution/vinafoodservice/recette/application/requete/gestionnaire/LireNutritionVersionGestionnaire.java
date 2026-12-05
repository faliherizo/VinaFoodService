package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireNutritionVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.service.NormesNutrition;
import ca.vinaitsolution.vinafoodservice.recette.application.service.SourcesNutrition;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentNormeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentVersionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutritionVersionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.CalculNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientExclu;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientNutritif;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NutrimentCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NutritionCalculee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Valeur nutritive par portion d'une version (VF-05b, ADR 0118), calculée à la lecture sur le contenu effectif : les composantes
 * choisies (EF-02) remplacent leur denrée prévue, sans créer de recette. Une lecture du catalogue ; vide si la recette ou la version
 * est inconnue ; sans unité « gramme » désignée, la réponse le dit et ne compte rien.
 */
public class LireNutritionVersionGestionnaire {

    private final SourcesNutrition sources;
    private final NormesNutrition normes;
    private final PorteeRecette portee;

    public LireNutritionVersionGestionnaire(SourcesNutrition sources, NormesNutrition normes, PorteeRecette portee) {
        this.sources = sources;
        this.normes = normes;
        this.portee = portee;
    }

    /**
     * @throws RecetteHorsPortee sans {@code recette.lire}
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee si un choix n'est pas prévu
     */
    public Optional<NutritionVersionVue> traiter(LireNutritionVersionRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        Optional<VersionLueVue> lue = sources.lecture().version(requete.locataire(), requete.recette(), requete.numero());
        if (lue.isEmpty()) {
            return Optional.empty();
        }
        ContenuVersion effectif = lue.get().contenu().substituer(requete.substitutions());
        Optional<UniteId> gramme = sources.parametres().charger(requete.locataire()).flatMap(ParametresNutrition::uniteMasse);
        return Optional.of(gramme.map(unite -> calculer(requete.locataire(), effectif, unite))
                .orElseGet(() -> vue(false, effectif, List.of(), List.of())));
    }

    private NutritionVersionVue calculer(LocataireId locataire, ContenuVersion effectif, UniteId gramme) {
        List<Ingredient> ingredients = effectif.ingredients();
        Set<UUID> identifiants = ingredients.stream().map(ingredient -> ingredient.denree().valeur()).collect(Collectors.toSet());
        Map<UUID, DenreeNutritive> denrees = identifiants.isEmpty() ? Map.of() : sources.denrees().denreesNutritives(locataire, identifiants);
        List<IngredientNutritif> nutritifs = IntStream.range(0, ingredients.size()).mapToObj(rang -> new IngredientNutritif(rang + 1,
                ingredients.get(rang).quantite(), denree(ingredients.get(rang), denrees))).toList();
        List<NutrimentNormeVue> tableau = normes.norme().nutriments();
        NutritionCalculee calculee = CalculNutrition.calculer(nutritifs, gramme, effectif.portionnement().portionsBase(),
                tableau.stream().map(NutrimentNormeVue::code).toList());
        return vue(true, effectif, nutriments(calculee.nutriments(), tableau), calculee.exclus());
    }

    /** Une denrée que le catalogue ne connaît plus est sans valeurs : elle est nommée par son identifiant, jamais comptée à 0. */
    private static DenreeNutritive denree(Ingredient ingredient, Map<UUID, DenreeNutritive> denrees) {
        return Optional.ofNullable(denrees.get(ingredient.denree().valeur())).orElseGet(() -> new DenreeNutritive(
                ingredient.denree().valeur().toString(), ingredient.quantite().unite(), Map.of(), Optional.empty()));
    }

    private List<NutrimentVersionVue> nutriments(List<NutrimentCalcule> calcules, List<NutrimentNormeVue> tableau) {
        Map<String, String> unites = tableau.stream().collect(Collectors.toMap(NutrimentNormeVue::code, NutrimentNormeVue::unite));
        Map<String, Integer> pourcentages = normes.norme().pourcentages(calcules.stream()
                .collect(Collectors.toMap(NutrimentCalcule::nutriment, NutrimentCalcule::parPortion)));
        return calcules.stream().map(calcule -> new NutrimentVersionVue(calcule.nutriment(), unites.get(calcule.nutriment()),
                calcule.parPortion(), normes.arrondi().arrondir(calcule.nutriment(), calcule.parPortion()),
                Optional.ofNullable(pourcentages.get(calcule.nutriment())), calcule.estComplet(), calcule.denreesManquantes())).toList();
    }

    private NutritionVersionVue vue(boolean estDesignee, ContenuVersion effectif, List<NutrimentVersionVue> nutriments,
                                    List<IngredientExclu> exclus) {
        return new NutritionVersionVue(estDesignee, effectif.portionnement().portionsBase().valeur(), normes.arrondi().reference(),
                normes.norme().reference(), nutriments, exclus);
    }
}
