package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Imputation d'un fait d'achat (commande envoyée, réception attestée, facture saisie) : la commande concernée, le fait et, pour une
 * facture, sa pièce (numéro et date).
 */
public record ImputerAchatCommande(LocataireId locataire, UUID commande, Fait fait) {

    /** Source, identifiant du fait et pièce (facture seulement). */
    public record Fait(SourceEcriture source, UUID id, Optional<Piece> piece) {

        public Fait {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(piece, "piece");
        }
    }

    /** Numéro et date d'une facture. */
    public record Piece(String numero, LocalDate date) {
    }
}
