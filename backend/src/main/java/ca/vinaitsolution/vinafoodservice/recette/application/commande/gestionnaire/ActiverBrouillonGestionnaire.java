package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ActiverBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.IngredientNonConforme;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Active le brouillon d'une recette (EF-01, ADR 0113) : l'ancienne version active est remplacée. Exige la portée de tout le
 * tenant ; chaque ingrédient et chaque substitut (EF-02) doit encore désigner une denrée active, dans une unité qu'elle sait
 * convertir (ADR 0108), et un substitut rester de la catégorie de la denrée prévue.
 */
public class ActiverBrouillonGestionnaire extends EditionRecetteGestionnaire {

    private final DenreesRecette denrees;

    public ActiverBrouillonGestionnaire(Services services, DenreesRecette denrees) {
        super(services);
        this.denrees = denrees;
    }

    @ModificationConfiguration(domaine = "recette.brouillon.activer", objet = "recette")
    public VersionAgregat traiter(ActiverBrouillonCommande commande) {
        Recette courante = charger(PermissionRecette.APPROUVER, commande.locataire(), commande.recette());
        Recette activee = courante.activerBrouillon(modification(commande.versionLue(), commande.auteur()));
        verifierIngredients(commande.locataire(), activee.versionActive().orElseThrow().contenu());
        return enregistrer(activee, commande.versionLue());
    }

    /** @throws IngredientNonConforme si une denrée est retirée ou inconnue, une unité devenue inconvertible, un substitut hors catégorie */
    private void verifierIngredients(LocataireId locataire, ContenuVersion contenu) {
        Set<UUID> identifiants = new HashSet<>();
        contenu.ingredients().forEach(ingredient -> {
            identifiants.add(ingredient.denree().valeur());
            ingredient.substituts().forEach(substitut -> identifiants.add(substitut.denree().valeur()));
        });
        Map<UUID, DenreeIngredientVue> connues = denrees.denrees(locataire, identifiants);
        for (Ingredient ingredient : contenu.ingredients()) {
            DenreeIngredientVue denree = Optional.ofNullable(connues.get(ingredient.denree().valeur())).filter(DenreeIngredientVue::estActive)
                    .orElseThrow(IngredientNonConforme::denreeRetiree);
            if (denree.facteurVersPrincipale(ingredient.quantite().unite().valeur()).isEmpty()) {
                throw IngredientNonConforme.uniteSansConversion();
            }
            ingredient.substituts().forEach(substitut -> verifierSubstitut(substitut, denree, connues));
        }
    }

    private static void verifierSubstitut(Substitut substitut, DenreeIngredientVue prevue, Map<UUID, DenreeIngredientVue> connues) {
        DenreeIngredientVue denree = Optional.ofNullable(connues.get(substitut.denree().valeur())).filter(DenreeIngredientVue::estActive)
                .orElseThrow(IngredientNonConforme::substitutRetire);
        if (denree.facteurVersPrincipale(substitut.quantite().unite().valeur()).isEmpty()) {
            throw IngredientNonConforme.substitutSansConversion();
        }
        if (!denree.categorieId().equals(prevue.categorieId())) {
            throw IngredientNonConforme.substitutAutreCategorie();
        }
    }
}
