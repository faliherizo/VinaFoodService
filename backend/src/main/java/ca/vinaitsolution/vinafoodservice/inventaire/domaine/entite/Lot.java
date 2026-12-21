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
 * Un lot congelé est un nouveau lot, enfant du lot d'origine s'il y en a un, dont la péremption est la date limite d'utilisation ; un
 * lot reçu par transfert est aussi l'enfant de son lot d'origine (ADR 0185).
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

    /**
     * Lot reçu par un transfert au site bénéficiaire (VF-58, ADR 0185) : même denrée, même numéro du fournisseur, même péremption et
     * même état de congélation que ce lot d'origine, sans lieu de stockage (celui du site bénéficiaire reste à ranger) ; enfant du lot
     * d'origine, ce qui garde la traçabilité d'un rappel d'un site à l'autre.
     */
    public Lot transferer(LotId nouveau, Ecriture reception) {
        return new Lot(nouveau, reception, denree, unite, new CaracteristiquesLot(caracteristiques.peremption(), caracteristiques.numero(),
                Optional.empty()), congeleLe, Optional.of(id));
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
