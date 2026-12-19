package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Fait à imputer au budget (VF-22, VF-41 ; ADR 0160, 0169), tel qu'il est rejoué par la file de reprise : un fait d'achat (commande
 * envoyée, réception attestée, facture saisie) dont l'imputation recalcule les cibles de la commande, ou des écritures directes (charge
 * interne, demande de crédit ou de charge émise). La source et l'identifiant du fait le rendent unique.
 */
public sealed interface FaitBudgetaire {

    int LIGNES_MAX = 20;

    SourceEcriture source();

    UUID fait();

    /** Fait d'achat : la commande concernée et, pour une facture, sa pièce. */
    record Achat(UUID commande, SourceEcriture source, UUID fait, Optional<Piece> piece) implements FaitBudgetaire {

        public Achat {
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(fait, "fait");
            Objects.requireNonNull(piece, "piece");
        }
    }

    /** Écritures directes : référence lisible, date d'effet, devise et lignes (1 à {@value #LIGNES_MAX}). */
    record Ecritures(SourceEcriture source, UUID fait, Reference reference, List<Ligne> lignes) implements FaitBudgetaire {

        public Ecritures {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(fait, "fait");
            Objects.requireNonNull(reference, "reference");
            lignes = List.copyOf(lignes);
            if (lignes.isEmpty() || lignes.size() > LIGNES_MAX) {
                throw new IllegalArgumentException("de 1 à " + LIGNES_MAX + " lignes");
            }
        }
    }

    /** Numéro et date d'une facture. */
    record Piece(String numero, LocalDate date) {

        public Piece {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(date, "date");
        }
    }

    /** Référence lisible, date d'effet et devise d'écritures directes. */
    record Reference(String libelle, LocalDate date, String devise) {

        public Reference {
            Objects.requireNonNull(libelle, "libelle");
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(devise, "devise");
        }
    }

    /** Site, nature et montant signé d'une écriture. */
    record Ligne(UUID site, NatureEcriture nature, BigDecimal montant) {

        public Ligne {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(montant, "montant");
        }
    }
}
