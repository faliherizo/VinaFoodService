package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Saisie d'une facture fournisseur, telle que reçue aux frontières : chaque valeur peut manquer, le domaine la juge. */
public record SaisirFactureCommande(LocataireId locataire, Entete entete, List<Ligne> lignes, Acteur auteur) {

    /** Numéro et date de la facture, numéro de la commande réglée et devise (CAD si absente). */
    public record Entete(Optional<String> numero, Optional<LocalDate> date, Optional<String> commandeNumero, Optional<String> devise) {

        public Entete {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(commandeNumero, "commandeNumero");
            Objects.requireNonNull(devise, "devise");
        }
    }

    /** Ligne saisie : denrée de la commande, quantité et prix facturés. */
    public record Ligne(Optional<UUID> denree, Optional<BigDecimal> quantite, Optional<BigDecimal> prix) {

        public Ligne {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(prix, "prix");
        }
    }

    public SaisirFactureCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(entete, "entete");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(auteur, "auteur");
    }
}
