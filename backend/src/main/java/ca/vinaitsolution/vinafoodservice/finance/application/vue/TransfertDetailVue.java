package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Transfert, ses lignes, ses actes (envoi, décision, réception), sa charge interne et sa version courante. */
public record TransfertDetailVue(TransfertVue transfert, List<LigneTransfertVue> lignes, Actes actes, Optional<ChargeInterneVue> charge,
                                 long version) {

    /** Ligne : rang, objet, quantité envoyée, coût unitaire, valeur, quantité reçue. */
    public record LigneTransfertVue(int rang, UUID objetId, String objetNom, Optional<UUID> uniteId, Quantites quantites,
                                    Valeurs valeurs) {
    }

    /** Envoyée et reçue. */
    public record Quantites(BigDecimal envoyee, Optional<BigDecimal> recue) {
    }

    /** Coût unitaire et valeur au cent. */
    public record Valeurs(BigDecimal coutUnitaire, BigDecimal valeur) {
    }

    /** Qui a envoyé, décidé, reçu ; motifs d'un refus ou d'un écart. */
    public record Actes(Acte envoi, Optional<Acte> decision, Optional<String> motifRefus, Optional<Acte> reception,
                        Optional<String> motifEcart) {
    }

    /** Personne (sujet) et instant. */
    public record Acte(String par, Instant le) {
    }

    public TransfertDetailVue {
        lignes = List.copyOf(lignes);
    }
}
