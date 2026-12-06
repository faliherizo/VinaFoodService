package ca.vinaitsolution.vinafoodservice.production.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.QuantitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;

import java.util.Objects;
import java.util.Optional;

/**
 * Production d'un mets à un repas d'un site (VF-13) : planifiée, produite, servie. Une seule par repas et par mets ; une nouvelle
 * saisie la corrige, en retenant son auteur et son instant. Le motif accompagne un écart au-delà du seuil du tenant.
 */
public record Production(ProductionId id, LocataireId locataire, Mets mets, QuantitesProduction quantites,
                         Optional<Motif> motifEcart, Saisie saisie) {

    /** Le repas et le mets produit, avec son nom au moment de la saisie. */
    public record Mets(Repas repas, RecetteId recette, String nom) {

        public Mets {
            Objects.requireNonNull(repas, "repas");
            Objects.requireNonNull(recette, "recette");
            Objects.requireNonNull(nom, "nom");
        }
    }

    public Production {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(quantites, "quantites");
        Objects.requireNonNull(motifEcart, "motifEcart");
        Objects.requireNonNull(saisie, "saisie");
    }

    /** La même production, corrigée : identifiant, repas et mets sont conservés. */
    public Production corrigee(QuantitesProduction nouvelles, Optional<Motif> motif, Saisie nouvelle) {
        return new Production(id, locataire, mets, nouvelles, motif, nouvelle);
    }
}
