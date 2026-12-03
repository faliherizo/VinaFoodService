package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;

/** Secret TOTP chiffré (AES-256-GCM, vecteur et étiquette compris, Base64) : seule forme conservée. Opaque pour le domaine. */
public record SecretChiffre(String encode) {

    public SecretChiffre {
        Objects.requireNonNull(encode, "encode");
        if (encode.isBlank()) {
            throw new IllegalArgumentException("Secret chiffré vide");
        }
    }

    @Override
    public String toString() {
        return "SecretChiffre[***]";
    }
}
