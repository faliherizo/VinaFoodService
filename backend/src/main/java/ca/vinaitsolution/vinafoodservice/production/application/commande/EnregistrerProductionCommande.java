package ca.vinaitsolution.vinafoodservice.production.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Production d'un repas : une ligne par mets, planifiée, produite et servie (VF-13). Les champs absents sont rapportés par le
 * gestionnaire, par champ.
 */
public record EnregistrerProductionCommande(LocataireId locataire, Repas repas, List<Ligne> lignes, Acteur auteur) {

    /** Site, jour et type de repas saisis. */
    public record Repas(Optional<UUID> siteId, Optional<LocalDate> jour, Optional<UUID> typeRepasId) {

        public Repas {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
        }
    }

    /** Un mets et ses portions ; le motif accompagne un écart au-delà du seuil du tenant. */
    public record Ligne(Optional<UUID> recetteId, BigDecimal planifiee, BigDecimal produite, BigDecimal servie, String motifEcart) {

        public Ligne {
            Objects.requireNonNull(recetteId, "recetteId");
        }
    }

    public EnregistrerProductionCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(repas, "repas");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(auteur, "auteur");
    }
}
