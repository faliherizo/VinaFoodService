package ca.vinaitsolution.vinafoodservice.recette.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutritionRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié {@link RepertoireDenrees} du catalogue (VF-04). */
@Component
public class DenreesRecetteAdaptateur implements DenreesRecette {

    private final RepertoireDenrees repertoire;

    public DenreesRecetteAdaptateur(RepertoireDenrees repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public Map<UUID, DenreeIngredientVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
        return repertoire.denrees(locataire, identifiants).stream().map(DenreesRecetteAdaptateur::vue)
                .collect(Collectors.toMap(DenreeIngredientVue::id, Function.identity()));
    }

    @Override
    public Map<UUID, DenreeNutritive> denreesNutritives(LocataireId locataire, Set<UUID> identifiants) {
        return repertoire.denrees(locataire, identifiants).stream().collect(Collectors.toMap(DenreeRepertorieeVue::id,
                DenreesRecetteAdaptateur::nutritive));
    }

    @Override
    public Set<UUID> contenantAllergene(LocataireId locataire, AllergeneId allergene) {
        return repertoire.contenantAllergene(locataire, allergene.valeur().toString());
    }

    @Override
    public List<DenreeIngredientVue> rechercher(LocataireId locataire, String texte) {
        return repertoire.rechercher(locataire, texte).stream().map(DenreesRecetteAdaptateur::vue).toList();
    }

    static DenreeIngredientVue vue(DenreeRepertorieeVue denree) {
        return new DenreeIngredientVue(denree.id(), denree.code(), denree.nom(), denree.estActive(), denree.categorieId(), denree.unitePrincipaleId(),
                denree.conversions(), denree.allergenes().entrySet().stream().collect(Collectors.toMap(
                        allergene -> new AllergeneId(allergene.getKey()), allergene -> PresenceAllergene.valueOf(allergene.getValue()))));
    }

    static DenreeNutritive nutritive(DenreeRepertorieeVue denree) {
        return new DenreeNutritive(denree.nom(), new UniteId(denree.unitePrincipaleId()), denree.conversions().entrySet().stream()
                .collect(Collectors.toMap(conversion -> new UniteId(conversion.getKey()), Map.Entry::getValue)),
                denree.nutrition().map(DenreesRecetteAdaptateur::valeurs));
    }

    /** Sans portion publiée, les valeurs sont « pour 100 g » ; avec elle, « par portion ». */
    private static ValeursDenree valeurs(NutritionRepertorieeVue nutrition) {
        Optional<Quantite> portion = nutrition.portion().map(declaree -> new Quantite(declaree.valeur(), new UniteId(declaree.uniteId())));
        return new ValeursDenree(portion, nutrition.nutriments());
    }
}
