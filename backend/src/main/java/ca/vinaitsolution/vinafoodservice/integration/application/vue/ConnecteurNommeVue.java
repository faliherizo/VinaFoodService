package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;

/** Connecteur accompagné du code et du nom de son fournisseur (vides si le fournisseur n'est plus au répertoire). */
public record ConnecteurNommeVue(ConnecteurVue connecteur, String fournisseurCode, String fournisseurNom) {

    public ConnecteurNommeVue {
        Objects.requireNonNull(connecteur, "connecteur");
        Objects.requireNonNull(fournisseurCode, "fournisseurCode");
        Objects.requireNonNull(fournisseurNom, "fournisseurNom");
    }
}
