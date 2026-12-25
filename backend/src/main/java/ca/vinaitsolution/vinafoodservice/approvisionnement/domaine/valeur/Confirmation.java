package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Confirmation du bon envoyé (VF-92) : origine, qui et quand. */
public record Confirmation(OrigineConfirmation origine, Acte acte) {

    public Confirmation {
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(acte, "acte");
    }
}
