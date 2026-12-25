package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Bon envoyé par API : la commande et le numéro d'avenant (0 : bon d'origine ; VF-92). */
public record ReferenceBon(UUID commande, int avenant) {

    public ReferenceBon {
        Objects.requireNonNull(commande, "commande");
        if (avenant < 0) {
            throw new IllegalArgumentException("Avenant négatif");
        }
    }
}
