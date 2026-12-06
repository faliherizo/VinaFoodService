package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Écriture du journal financier (EF-51 ; ADR 0160) : un montant signé, au cent, d'une nature, imputé à un site et à une date, né d'un
 * fait (commande, réception, facture, débours, transfert, demande). Pièce immuable : une correction est une nouvelle écriture.
 */
public record Ecriture(EcritureId id, LocataireId locataire, Imputation imputation, Mouvement mouvement, Origine origine, Acte inscrite) {

    /** Site qui porte l'écriture et date d'effet. */
    public record Imputation(SiteId site, LocalDate date) {

        public Imputation {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(date, "date");
        }
    }

    /** Nature, montant signé non nul au cent (un débours est positif) et devise. */
    public record Mouvement(NatureEcriture nature, BigDecimal montant, Devise devise) {

        public Mouvement {
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(devise, "devise");
            montant = montant.setScale(Valorisation.DECIMALES_MONTANT, RoundingMode.HALF_UP);
            if (montant.signum() == 0 || nature == NatureEcriture.DEBOURS && montant.signum() < 0) {
                throw new IllegalArgumentException("montant d'écriture");
            }
        }
    }

    /** Fait d'origine, son identifiant et sa référence lisible ; commande et facture de rattachement, s'il y a lieu. */
    public record Origine(SourceEcriture source, UUID fait, String reference, Rattachement rattachement) {

        public Origine {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(fait, "fait");
            Objects.requireNonNull(reference, "reference");
            Objects.requireNonNull(rattachement, "rattachement");
        }
    }

    /** Commande d'achat et facture que l'écriture concerne ; aucune pour une charge interne. */
    public record Rattachement(Optional<UUID> commande, Optional<FactureId> facture) {

        public static final Rattachement AUCUN = new Rattachement(Optional.empty(), Optional.empty());

        public Rattachement {
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(facture, "facture");
        }
    }

    public Ecriture {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(imputation, "imputation");
        Objects.requireNonNull(mouvement, "mouvement");
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(inscrite, "inscrite");
    }
}
