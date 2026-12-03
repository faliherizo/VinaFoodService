package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;
import java.util.regex.Pattern;

/** Attestation de destruction (MT-09 b, règle 4) : l'effacement et l'empreinte SHA-256 hexadécimale de son contenu canonique. */
public record Attestation(Effacement effacement, String empreinte) {

    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

    public Attestation {
        Objects.requireNonNull(effacement, "effacement");
        if (empreinte == null || !SHA256.matcher(empreinte).matches()) {
            throw new IllegalArgumentException("empreinte SHA-256 attendue");
        }
    }
}
