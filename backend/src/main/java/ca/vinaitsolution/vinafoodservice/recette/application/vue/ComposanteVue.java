package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;

import java.util.Optional;

/**
 * Choix possible d'une composante substituable (EF-02) : la denrée prévue ou l'un de ses substituts, sa quantité pour les portions
 * de base, sa denrée au catalogue (absente si le catalogue ne la connaît plus) et s'il est le choix retenu par la lecture.
 */
public record ComposanteVue(DenreeId denree, Quantite quantite, Optional<DenreeIngredientVue> catalogue, boolean estPrevue,
                            boolean estRetenue) {
}
