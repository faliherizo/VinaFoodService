package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Réponse du fournisseur à une demande émise : qui l'a donnée ou consignée, quand, acceptée ou refusée (motif), par quel canal
 * (ADR 0174) et, pour une acceptation partielle, le montant accepté (ADR 0209).
 */
public record ReponseFournisseur(Acte acte, boolean estAcceptee, Optional<Justification> motifRefus, CanalRepondant canal,
                                 Optional<BigDecimal> montantAccepte) {

    public ReponseFournisseur {
        Objects.requireNonNull(acte, "acte");
        Objects.requireNonNull(motifRefus, "motifRefus");
        Objects.requireNonNull(canal, "canal");
        Objects.requireNonNull(montantAccepte, "montantAccepte");
    }
}
