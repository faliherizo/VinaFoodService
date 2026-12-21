package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Transfert, ses lignes, ses actes (envoi, décision, réception), sa charge interne et sa version courante. */
public record TransfertDetailVue(TransfertVue transfert, List<LigneTransfertVue> lignes, Actes actes, Optional<ChargeInterneVue> charge,
                                 long version) {

    /** Ligne : rang, objet, quantité envoyée, coût unitaire, valeur, quantité reçue ; lots désignés ou sortis (VF-58). */
    public record LigneTransfertVue(int rang, UUID objetId, String objetNom, Optional<UUID> uniteId, Quantites quantites,
                                    Valeurs valeurs, List<LotStockVue> lots) {

        public LigneTransfertVue {
            lots = List.copyOf(lots);
        }
    }

    /** Envoyée et reçue. */
    public record Quantites(BigDecimal envoyee, Optional<BigDecimal> recue) {
    }

    /** Coût unitaire et valeur au cent. */
    public record Valeurs(BigDecimal coutUnitaire, BigDecimal valeur) {
    }

    /** Qui a envoyé, décidé, reçu ; motifs d'un refus ou d'un écart ; qui a annulé et pourquoi (VF-58). */
    public record Actes(Acte envoi, Optional<Acte> decision, Optional<String> motifRefus, Optional<Acte> reception,
                        Optional<String> motifEcart, Annulation annulation) {
    }

    /** Annulation d'un transfert en transit : qui, quand et son motif ; vide pour un transfert jamais annulé. */
    public record Annulation(Optional<Acte> acte, Optional<String> motif) {

        public static final Annulation AUCUNE = new Annulation(Optional.empty(), Optional.empty());
    }

    /** Personne (sujet) et instant. */
    public record Acte(String par, Instant le) {
    }

    public TransfertDetailVue {
        lignes = List.copyOf(lignes);
    }
}
