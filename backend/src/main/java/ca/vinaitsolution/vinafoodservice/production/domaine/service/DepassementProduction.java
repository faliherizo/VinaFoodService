package ca.vinaitsolution.vinafoodservice.production.domaine.service;

import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;

import java.util.List;
import java.util.Optional;

/**
 * Contrôle de cohérence d'une perte de mets (EF-63) : la perte ne dépasse pas ce qui a été produit. La référence est le produit du
 * même mets au même repas ; sans repas, le produit du mets sur toute la journée. Sans production enregistrée, il n'y a rien à
 * comparer (une perte peut précéder la saisie de la production).
 */
public final class DepassementProduction {

    private DepassementProduction() {
    }

    /** Portions produites qui servent de référence, si au moins une production du mets a un produit. */
    public static Optional<Quantite> reference(List<Production> duJour, Optional<TypeRepasId> repas, RecetteId recette) {
        return duJour.stream()
                .filter(production -> production.mets().recette().equals(recette))
                .filter(production -> repas.map(type -> production.mets().repas().type().equals(type)).orElse(true))
                .flatMap(production -> production.quantites().produite().stream())
                .reduce(Quantite::plus);
    }

    /** Vrai si la quantité perdue dépasse la référence. */
    public static boolean depasse(Quantite perdue, Optional<Quantite> reference) {
        return reference.map(perdue::depasse).orElse(false);
    }
}
