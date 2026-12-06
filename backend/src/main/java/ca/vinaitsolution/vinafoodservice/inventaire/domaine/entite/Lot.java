package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Lot d'une denrée au site (EF-34 ; MCD LOT ; ADR 0132) : écrit une fois, jamais modifié. Sa quantité restante est la somme de ses
 * imputations, dans l'unité principale de la denrée ; il ne porte pas de valeur propre (coût moyen pondéré de la position, ADR 0124).
 * Un lot congelé est un nouveau lot, enfant du lot d'origine s'il y en a un, dont la péremption est la date limite d'utilisation.
 */
public record Lot(LotId id, Ecriture creation, DenreeId denree, UniteId unite, CaracteristiquesLot caracteristiques,
                  Optional<LocalDate> congeleLe, Optional<LotId> parent) {

    public Lot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(creation, "creation");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(caracteristiques, "caracteristiques");
        Objects.requireNonNull(congeleLe, "congeleLe");
        Objects.requireNonNull(parent, "parent");
        if (!caracteristiques.estIdentifiable()) {
            throw new IllegalArgumentException("un lot porte une péremption ou un numéro");
        }
        if (congeleLe.isPresent() && caracteristiques.peremption().isEmpty()) {
            throw new IllegalArgumentException("un lot congelé porte sa date limite d'utilisation");
        }
    }

    /** Lot congelé tiré de ce lot : même denrée et même numéro, rangé au congélateur, périmé à la date limite d'utilisation. */
    public Lot congeler(LotId nouveau, Ecriture ecriture, MiseAuCongelateur mise) {
        return new Lot(nouveau, ecriture, denree, unite, new CaracteristiquesLot(Optional.of(mise.limite()), caracteristiques.numero(),
                Optional.of(mise.congelateur())), Optional.of(mise.congeleLe()), Optional.of(id));
    }

    /** Jour de congélation, date limite d'utilisation qui en découle et lieu de stockage du congélateur. */
    public record MiseAuCongelateur(LocalDate congeleLe, LocalDate limite, LieuId congelateur) {

        public MiseAuCongelateur {
            Objects.requireNonNull(congeleLe, "congeleLe");
            Objects.requireNonNull(limite, "limite");
            Objects.requireNonNull(congelateur, "congelateur");
        }

        /** Les caractéristiques d'un lot congelé tiré du stock hors lot : sans numéro. */
        public CaracteristiquesLot caracteristiques() {
            return new CaracteristiquesLot(Optional.of(limite), Optional.empty(), Optional.of(congelateur));
        }
    }
}
