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

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Active le brouillon d'une recette (EF-01, ADR 0113) : l'ancienne version active est remplacée. Exige la portée de tout le
 * tenant ; chaque ingrédient doit encore désigner une denrée active, dans une unité qu'elle sait convertir (ADR 0108).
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

    /** @throws IngredientNonConforme si une denrée est retirée ou inconnue, ou une unité devenue inconvertible */
    private void verifierIngredients(LocataireId locataire, ContenuVersion contenu) {
        Map<UUID, DenreeIngredientVue> connues = denrees.denrees(locataire, contenu.ingredients().stream()
                .map(ingredient -> ingredient.denree().valeur()).collect(Collectors.toSet()));
        for (Ingredient ingredient : contenu.ingredients()) {
            DenreeIngredientVue denree = connues.get(ingredient.denree().valeur());
            if (denree == null || !denree.estActive()) {
                throw IngredientNonConforme.denreeRetiree();
            }
            if (denree.facteurVersPrincipale(ingredient.quantite().unite().valeur()).isEmpty()) {
                throw IngredientNonConforme.uniteSansConversion();
            }
        }
    }
}
