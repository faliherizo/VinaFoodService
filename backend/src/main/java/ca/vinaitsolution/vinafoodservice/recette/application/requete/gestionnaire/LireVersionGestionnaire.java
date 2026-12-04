package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.service.AllergenesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergeneRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.EchelleVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.IngredientEchelonneVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.MiseALEchelle;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Une version lue (CA-12), avec son rendement, sa mise à l'échelle (CA-14, un seul arrondi) et ses allergènes calculés (CA-13),
 * en une lecture du catalogue ; vide si la recette ou la version est inconnue.
 */
public class LireVersionGestionnaire {

    private final RecetteLecture lecture;
    private final DenreesRecette denrees;
    private final PorteeRecette portee;

    public LireVersionGestionnaire(RecetteLecture lecture, DenreesRecette denrees, PorteeRecette portee) {
        this.lecture = lecture;
        this.denrees = denrees;
        this.portee = portee;
    }

    public Optional<VersionRecetteVue> traiter(LireVersionRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        Optional<VersionLueVue> lue = lecture.version(requete.locataire(), requete.recette(), requete.numero());
        if (lue.isEmpty()) {
            return Optional.empty();
        }
        ContenuVersion contenu = lue.get().contenu();
        MiseALEchelle echelle = MiseALEchelle.de(contenu.portionnement().portionsBase(),
                requete.portions().orElse(contenu.portionnement().portionsBase().valeur()));
        return Optional.of(enrichir(requete.locataire(), lue.get(), echelle));
    }

    private VersionRecetteVue enrichir(LocataireId locataire, VersionLueVue lue, MiseALEchelle echelle) {
        List<UUID> ingredients = lue.contenu().ingredients().stream().map(ingredient -> ingredient.denree().valeur()).toList();
        Map<UUID, DenreeIngredientVue> connues = ingredients.isEmpty() ? Map.of()
                : denrees.denrees(locataire, ingredients.stream().collect(Collectors.toSet()));
        List<AllergeneRecetteVue> allergenes = AllergenesRecette.calculer(ingredients, connues).stream()
                .map(calcule -> new AllergeneRecetteVue(calcule.allergene().valeur(), calcule.presence().name(),
                        calcule.denrees().stream().map(denree -> connues.get(denree.valeur()).nom()).toList())).toList();
        return new VersionRecetteVue(lue, lue.contenu().portionnement().pertes().rendement(),
                new EchelleVue(echelle.portions(), echelle.facteur()), echelonner(lue.contenu(), connues, echelle), allergenes);
    }

    private static List<IngredientEchelonneVue> echelonner(ContenuVersion contenu, Map<UUID, DenreeIngredientVue> connues,
                                                           MiseALEchelle echelle) {
        List<IngredientEchelonneVue> echelonnes = new ArrayList<>();
        for (Ingredient ingredient : contenu.ingredients()) {
            Optional<DenreeIngredientVue> denree = Optional.ofNullable(connues.get(ingredient.denree().valeur()));
            BigDecimal quantite = ingredient.quantite().valeur();
            Optional<BigDecimal> enPrincipale = denree.flatMap(connue -> connue.facteurVersPrincipale(ingredient.quantite().unite().valeur()))
                    .map(facteur -> echelle.enUnitePrincipale(quantite, facteur));
            echelonnes.add(new IngredientEchelonneVue(echelonnes.size() + 1, ingredient, denree, echelle.quantite(quantite), enPrincipale));
        }
        return echelonnes;
    }
}
