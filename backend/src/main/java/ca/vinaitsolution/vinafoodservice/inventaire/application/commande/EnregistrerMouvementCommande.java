package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

/**
 * Mouvement annoncé par un autre module (VF-11, CA-4 ; ADR 0123) : entrée de réception (VF-10), sortie de production et perte
 * (VF-13), sortie de traiteur, transfert (VF-23). La quantité est signée selon la nature, dans l'unité de l'événement ; le coût
 * unitaire, par cette unité, est exigé pour une entrée. Idempotente sur l'origine et la denrée. Une entrée (ou un transfert entrant)
 * qui porte une péremption ou un numéro de lot crée son lot (VF-12, EF-34 ; ADR 0132).
 */
public record EnregistrerMouvementCommande(LocataireId locataire, SiteId site, Mouvement mouvement, Provenance provenance) {

    /** Denrée, nature, quantité signée dans l'unité de l'événement, coût par cette unité, lot facultatif d'une entrée. */
    public record Mouvement(DenreeId denree, NatureMouvement nature, QuantiteSaisie quantite, Optional<BigDecimal> coutUnitaire,
                            Optional<CaracteristiquesLot> lot) {

        /** Mouvement sans lot (sortie, perte, entrée sans péremption). */
        public Mouvement(DenreeId denree, NatureMouvement nature, QuantiteSaisie quantite, Optional<BigDecimal> coutUnitaire) {
            this(denree, nature, quantite, coutUnitaire, Optional.empty());
        }
    }

    /** Origine (type et objet), personne à l'origine de l'événement, instant où le mouvement a eu lieu. */
    public record Provenance(OrigineMouvement origine, Acteur auteur, Instant survenuLe) {
    }
}
