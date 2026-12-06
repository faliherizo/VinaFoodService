package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SurplusInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Congélation validée : le produit (surplus, ou denrée et son lot d'origine facultatif), la quantité dans l'unité principale ou en
 * portions, la conservation et l'emplacement. Les quantités disponibles se vérifient ensuite, sous le verrou du site.
 */
public record CongelationValidee(Produit produit, Congelation.Conservation conservation, Emplacement emplacement) {

    /** Surplus, ou denrée et lot d'origine ; quantité. */
    public record Produit(Optional<SurplusInventaireVue> surplus, Optional<DenreeInventaireVue> denree, Optional<Lot> lot,
                          BigDecimal quantite) {
    }
}
