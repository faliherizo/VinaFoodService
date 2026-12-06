package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LignePriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Article d'une prise tel qu'on le montre : le théorique n'est révélé que hors du comptage à l'aveugle, pour un compte à confirmer
 * ou une prise terminée (VF-11, CA-8) ; l'écart l'accompagne quand la denrée est comptée.
 */
public final class PresentationLignes {

    private PresentationLignes() {
    }

    /** Ligne lue d'une prise : compte et confirmation. */
    public record Compte(Optional<BigDecimal> quantite, boolean aConfirmer) {
    }

    public static LignePriseVue ligne(DenreeInventaireVue denree, Compte compte, Optional<BigDecimal> theoriqueRevele) {
        return new LignePriseVue(denree.id(), denree.code(), denree.nom(), denree.conversions().unitePrincipale().valeur(),
                denree.conversions().unites(), compte.quantite(), compte.aConfirmer(), theoriqueRevele.map(theorique -> revele(compte, theorique)));
    }

    /** Révélé : hors comptage à l'aveugle, compte à confirmer, ou prise terminée. */
    public static boolean estRevele(boolean comptageAveugle, boolean aConfirmer, boolean estTerminee) {
        return !comptageAveugle || aConfirmer || estTerminee;
    }

    private static LignePriseVue.Revele revele(Compte compte, BigDecimal theorique) {
        Optional<Ecart> ecart = compte.quantite().map(quantite -> new Ecart(quantite, theorique));
        return new LignePriseVue.Revele(theorique, ecart.map(Ecart::quantite), ecart.flatMap(Ecart::pourcentage));
    }
}
