package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/**
 * Objet qu'un avis annonce (VF-92) : son identifiant opaque et son rang (pour un bon de commande, le numéro d'avenant, 0 pour le bon
 * d'origine). Jamais son contenu.
 */
public record ReferenceAvis(UUID objet, int rang) {

    public ReferenceAvis {
        Objects.requireNonNull(objet, "objet");
        if (rang < 0) {
            throw new IllegalArgumentException("Rang négatif");
        }
    }
}
