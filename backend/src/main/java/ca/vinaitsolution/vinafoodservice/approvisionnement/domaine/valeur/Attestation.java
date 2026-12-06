package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Attestation de la réception par le chef (EF-40) : qui, quand, ce qui entre en inventaire (EF-42) et la demande de remboursement des
 * retours, s'il y en a.
 */
public record Attestation(Acte par, List<EntreeRecue> entrees, Optional<DemandeRemboursement> demande) {

    public Attestation {
        Objects.requireNonNull(par, "par");
        entrees = List.copyOf(entrees);
        Objects.requireNonNull(demande, "demande");
    }
}
