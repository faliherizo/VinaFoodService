package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande telle que listée : numéro, site et fournisseur (noms résolus à la lecture, vides si l'organisation ne les connaît plus),
 * livraison prévue, état, montant et nombre de lignes.
 */
public record CommandeVue(UUID id, String numero, Destination destination, LocalDate livraisonLe, Bilan bilan) {

    /** Site et fournisseur, avec leurs noms. */
    public record Destination(UUID siteId, Optional<String> site, UUID fournisseurId, Optional<String> fournisseur) {

        public Destination {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseurId, "fournisseurId");
            Objects.requireNonNull(fournisseur, "fournisseur");
        }

        public Destination nommee(Optional<String> nomSite, Optional<String> nomFournisseur) {
            return new Destination(siteId, nomSite, fournisseurId, nomFournisseur);
        }
    }

    /** État, montant et nombre de lignes. */
    public record Bilan(String etat, BigDecimal montant, int lignes) {

        public Bilan {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(montant, "montant");
        }
    }

    public CommandeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(livraisonLe, "livraisonLe");
        Objects.requireNonNull(bilan, "bilan");
    }

    public CommandeVue nommee(Optional<String> site, Optional<String> fournisseur) {
        return new CommandeVue(id, numero, destination.nommee(site, fournisseur), livraisonLe, bilan);
    }
}
