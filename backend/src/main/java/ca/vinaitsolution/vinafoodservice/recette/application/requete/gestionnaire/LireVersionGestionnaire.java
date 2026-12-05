package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.service.AllergenesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergeneRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ComposanteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.EchelleVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.IngredientEchelonneVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.MiseALEchelle;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Une version lue (CA-12), avec son rendement, sa mise à l'échelle (CA-14, un seul arrondi) et ses allergènes calculés (CA-13),
 * en une lecture du catalogue ; vide si la recette ou la version est inconnue. Les composantes choisies (EF-02) remplacent leur
 * denrée prévue avant la mise à l'échelle et le calcul des allergènes : la recette, elle, ne change pas.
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

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee si un choix n'est pas prévu */
    public Optional<VersionRecetteVue> traiter(LireVersionRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        Optional<VersionLueVue> lue = lecture.version(requete.locataire(), requete.recette(), requete.numero());
        if (lue.isEmpty()) {
            return Optional.empty();
        }
        ContenuVersion prevu = lue.get().contenu();
        ContenuVersion effectif = prevu.substituer(requete.substitutions());
        MiseALEchelle echelle = MiseALEchelle.de(prevu.portionnement().portionsBase(),
                requete.portions().orElse(prevu.portionnement().portionsBase().valeur()));
        return Optional.of(enrichir(requete.locataire(), lue.get(), effectif, echelle));
    }

    /** {@code lue} porte le contenu prévu ; {@code effectif} est ce contenu après les substitutions choisies. */
    private VersionRecetteVue enrichir(LocataireId locataire, VersionLueVue lue, ContenuVersion effectif, MiseALEchelle echelle) {
        Map<UUID, DenreeIngredientVue> connues = connues(locataire, lue.contenu());
        List<UUID> effectifs = effectif.ingredients().stream().map(ingredient -> ingredient.denree().valeur()).toList();
        List<AllergeneRecetteVue> allergenes = AllergenesRecette.calculer(effectifs, connues).stream()
                .map(calcule -> new AllergeneRecetteVue(calcule.allergene().valeur(), calcule.presence().name(),
                        calcule.denrees().stream().map(denree -> connues.get(denree.valeur()).nom()).toList())).toList();
        return new VersionRecetteVue(lue, effectif.portionnement().pertes().rendement(),
                new EchelleVue(echelle.portions(), echelle.facteur()), echelonner(lue.contenu().ingredients(), effectif, connues, echelle),
                allergenes);
    }

    /** Denrées des ingrédients prévus et de tous leurs substituts, en une lecture du catalogue. */
    private Map<UUID, DenreeIngredientVue> connues(LocataireId locataire, ContenuVersion prevu) {
        Set<UUID> identifiants = new HashSet<>();
        prevu.ingredients().forEach(ingredient -> {
            identifiants.add(ingredient.denree().valeur());
            ingredient.substituts().forEach(substitut -> identifiants.add(substitut.denree().valeur()));
        });
        return identifiants.isEmpty() ? Map.of() : denrees.denrees(locataire, identifiants);
    }

    private static List<IngredientEchelonneVue> echelonner(List<Ingredient> prevus, ContenuVersion effectif,
                                                           Map<UUID, DenreeIngredientVue> connues, MiseALEchelle echelle) {
        List<IngredientEchelonneVue> echelonnes = new ArrayList<>();
        for (Ingredient ingredient : effectif.ingredients()) {
            Optional<DenreeIngredientVue> denree = Optional.ofNullable(connues.get(ingredient.denree().valeur()));
            BigDecimal quantite = ingredient.quantite().valeur();
            Optional<BigDecimal> enPrincipale = denree.flatMap(connue -> connue.facteurVersPrincipale(ingredient.quantite().unite().valeur()))
                    .map(facteur -> echelle.enUnitePrincipale(quantite, facteur));
            echelonnes.add(new IngredientEchelonneVue(echelonnes.size() + 1, ingredient, denree, echelle.quantite(quantite), enPrincipale,
                    composantes(prevus.get(echelonnes.size()), ingredient.denree(), connues)));
        }
        return echelonnes;
    }

    /** Choix d'une composante substituable : la denrée prévue d'abord, puis ses substituts ; vide pour une denrée fixe. */
    private static List<ComposanteVue> composantes(Ingredient prevu, DenreeId retenue, Map<UUID, DenreeIngredientVue> connues) {
        if (!prevu.estSubstituable()) {
            return List.of();
        }
        List<ComposanteVue> composantes = new ArrayList<>();
        composantes.add(new ComposanteVue(prevu.denree(), prevu.quantite(), Optional.ofNullable(connues.get(prevu.denree().valeur())),
                true, prevu.denree().equals(retenue)));
        prevu.substituts().forEach(substitut -> composantes.add(new ComposanteVue(substitut.denree(), substitut.quantite(),
                Optional.ofNullable(connues.get(substitut.denree().valeur())), false, substitut.denree().equals(retenue))));
        return composantes;
    }
}
