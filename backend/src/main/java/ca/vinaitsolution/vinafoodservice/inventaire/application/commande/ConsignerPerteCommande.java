package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Perte inscrite au registre de la production (VF-13, ADR 0131) : la denrée perdue, positive dans son unité principale (vide pour un
 * mets, déjà sorti par la production), la perte et celle qu'elle corrige, s'il y en a une.
 */
public record ConsignerPerteCommande(LocataireId locataire, SiteId site, Optional<Perdue> perdue, Origines origines) {

    /** Denrée, quantité perdue (positive) et unité. */
    public record Perdue(DenreeId denree, BigDecimal quantite, UniteId unite) {

        public Perdue {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(unite, "unite");
        }
    }

    /** La perte et celle qu'elle remplace. */
    public record Origines(UUID perte, Optional<UUID> corrige) {

        public Origines {
            Objects.requireNonNull(perte, "perte");
            Objects.requireNonNull(corrige, "corrige");
        }
    }
}
