package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Émetteur du fournisseur (unique sur la plateforme) et adresse de ses clés, déjà admises par la politique d'adresse. */
public record AdressesFournisseur(String emetteur, String cles) {

    public AdressesFournisseur {
        Objects.requireNonNull(emetteur, "emetteur");
        Objects.requireNonNull(cles, "cles");
    }
}
