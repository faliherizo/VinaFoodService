package ca.vinaitsolution.vinafoodservice.production.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Inscription d'une perte au registre (EF-46, EF-50). {@code confirmerDepassement} confirme une perte de mets supérieure à la
 * production enregistrée (EF-63).
 */
public record EnregistrerPerteCommande(LocataireId locataire, Constat constat, Classement classement, boolean confirmerDepassement,
                                       Acteur auteur) {

    /** Site, jour, repas facultatif, objet (nature et identifiant) et quantité saisis. */
    public record Constat(Optional<UUID> siteId, Optional<LocalDate> jour, Optional<UUID> typeRepasId, Objet objet,
                          BigDecimal quantite) {

        public Constat {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(objet, "objet");
        }
    }

    /** {@code METS} ou {@code DENREE}, et l'identifiant du mets ou de la denrée. */
    public record Objet(String nature, Optional<UUID> id) {

        public Objet {
            Objects.requireNonNull(id, "id");
        }
    }

    /** Catégorie, cause, lieu et commentaire saisis. */
    public record Classement(Optional<UUID> categorieId, Optional<UUID> causeId, Optional<UUID> lieuId, String commentaire) {

        public Classement {
            Objects.requireNonNull(categorieId, "categorieId");
            Objects.requireNonNull(causeId, "causeId");
            Objects.requireNonNull(lieuId, "lieuId");
        }
    }

    public EnregistrerPerteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(constat, "constat");
        Objects.requireNonNull(classement, "classement");
        Objects.requireNonNull(auteur, "auteur");
    }
}
