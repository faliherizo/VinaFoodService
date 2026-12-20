package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Réponse du fournisseur à une demande émise : qui l'a donnée ou consignée, quand, acceptée ou refusée (motif), et par quel canal
 * (ADR 0174).
 */
public record ReponseFournisseur(Acte acte, boolean estAcceptee, Optional<Justification> motifRefus, CanalRepondant canal) {

    public ReponseFournisseur {
        Objects.requireNonNull(acte, "acte");
        Objects.requireNonNull(motifRefus, "motifRefus");
        Objects.requireNonNull(canal, "canal");
    }
}
