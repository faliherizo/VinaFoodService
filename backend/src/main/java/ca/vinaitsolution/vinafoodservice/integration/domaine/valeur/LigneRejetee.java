package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Ligne mise en quarantaine lors d'un chargement comptable (VF-27) : rang dans la réponse (à partir de 1), référence du document
 * comptable (au plus {@value #REFERENCE_MAXIMUM} caractères, tronquée) et motif stable. Aucun montant ni donnée personnelle : la ligne
 * se relit dans le système comptable par sa référence.
 */
public record LigneRejetee(int rang, Optional<String> reference, String motif) {

    public static final int REFERENCE_MAXIMUM = 40;

    public LigneRejetee {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(motif, "motif");
        if (rang < 1) {
            throw new IllegalArgumentException("Rang de ligne invalide");
        }
        reference = reference.map(String::strip).filter(texte -> !texte.isEmpty())
                .map(texte -> texte.length() > REFERENCE_MAXIMUM ? texte.substring(0, REFERENCE_MAXIMUM) : texte);
    }
}
