package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Demande lue en détail : son en-tête, son motif, ses lignes figées avec leurs facteurs (ADR 0104) et ses actes. */
public record DemandeDetailVue(DemandeVue demande, String motif, List<Ligne> lignes, Actes actes) {

    /** Ligne : denrée, nom, montant demandé et facteurs de l'écart. */
    public record Ligne(UUID denreeId, String designation, BigDecimal montant, FacteursEcart facteurs) {
    }

    /** Émission, réponse du fournisseur et règlement, chacun absent tant qu'il n'a pas eu lieu. */
    public record Actes(Optional<Acte> emission, Optional<Reponse> reponse, Optional<Acte> reglement) {
    }

    /** Qui, et quand. */
    public record Acte(String par, Instant le) {
    }

    /**
     * Réponse : qui, quand, acceptée ou refusée, le motif d'un refus, le canal ({@code CONSIGNEE} ou {@code PORTAIL_FOURNISSEUR}) et le
     * montant accepté d'une acceptation partielle (ADR 0209).
     */
    public record Reponse(Acte acte, boolean estAcceptee, Optional<String> motifRefus, String canal, Optional<BigDecimal> montantAccepte) {
    }

    public DemandeDetailVue {
        lignes = List.copyOf(lignes);
    }
}
