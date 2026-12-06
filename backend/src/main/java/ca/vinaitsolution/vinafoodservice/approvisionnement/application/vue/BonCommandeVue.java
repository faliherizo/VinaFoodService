package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;

/** Bon de commande à rendre : la commande envoyée, ses noms résolus, et la langue du document (fr-CA ou en-CA). */
public record BonCommandeVue(CommandeDetailVue commande, String langue) {

    public BonCommandeVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(langue, "langue");
    }
}
