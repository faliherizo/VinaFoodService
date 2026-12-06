package ca.vinaitsolution.vinafoodservice.menu.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.ChiffragesPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.ChiffragePublieVue;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ChiffragesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsChiffreVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le chiffrage détaillé du coût de revient (port publié {@link ChiffragesPublies}, ADR 0152) : la quantité
 * de chaque ingrédient est ramenée à une portion (quantité des portions de base ÷ portions de base) ; rien n'est enregistré.
 */
@Component
public class ChiffragesMenuAdaptateur implements ChiffragesMenu {

    private final ChiffragesPublies chiffrages;

    public ChiffragesMenuAdaptateur(ChiffragesPublies chiffrages) {
        this.chiffrages = chiffrages;
    }

    @Override
    public Map<RecetteId, MetsChiffreVue> chiffrages(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes) {
        CoutsPublies.Demande demande = new CoutsPublies.Demande(site.valeur(), jour,
                recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet()));
        return chiffrages.chiffrages(locataire, demande).stream().map(ChiffragesMenuAdaptateur::vue)
                .collect(Collectors.toMap(vue -> new RecetteId(vue.recetteId()), Function.identity()));
    }

    private static MetsChiffreVue vue(ChiffragePublieVue chiffrage) {
        BigDecimal portions = BigDecimal.valueOf(chiffrage.portionsBase());
        return new MetsChiffreVue(chiffrage.recetteId(), chiffrage.nom(), chiffrage.ingredients().stream()
                .map(ingredient -> new MetsChiffreVue.Ingredient(ingredient.denreeId(), ingredient.nom(), ingredient.unitePrincipaleId(),
                        ingredient.quantite().map(quantite -> quantite.divide(portions, MathContext.DECIMAL128)),
                        ingredient.coutUnitaire())).toList());
    }
}
