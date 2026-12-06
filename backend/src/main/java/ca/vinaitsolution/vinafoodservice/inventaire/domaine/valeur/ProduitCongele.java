package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce qui est congelé (EF-44), avec son nom au moment de l'inscription : une denrée — le lot congelé qui la porte désormais — ou un
 * surplus de production (mets en portions, hors de la valeur de l'inventaire).
 */
public record ProduitCongele(TypeProduitCongele type, String nom, Optional<DenreeId> denree, Optional<LotId> lot,
                             Optional<SurplusId> surplus) {

    public ProduitCongele {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(surplus, "surplus");
        boolean estDenree = denree.isPresent() && lot.isPresent() && surplus.isEmpty();
        boolean estSurplus = surplus.isPresent() && denree.isEmpty() && lot.isEmpty();
        if (type == TypeProduitCongele.DENREE ? !estDenree : !estSurplus) {
            throw new IllegalArgumentException("produit congelé incohérent avec son type " + type);
        }
    }

    public static ProduitCongele denree(DenreeId denree, LotId lotCongele, String nom) {
        return new ProduitCongele(TypeProduitCongele.DENREE, nom, Optional.of(denree), Optional.of(lotCongele), Optional.empty());
    }

    public static ProduitCongele surplus(SurplusId surplus, String nom) {
        return new ProduitCongele(TypeProduitCongele.SURPLUS, nom, Optional.empty(), Optional.empty(), Optional.of(surplus));
    }
}
