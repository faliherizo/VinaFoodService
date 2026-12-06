package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;

/** Prix d'un article tel que l'API du fournisseur le publie : code produit et prix en texte, contrôlés ensuite comme un fichier (VF-03). */
public record PrixTireVue(String codeProduit, String prix) {

    public PrixTireVue {
        Objects.requireNonNull(codeProduit, "codeProduit");
        Objects.requireNonNull(prix, "prix");
    }
}
