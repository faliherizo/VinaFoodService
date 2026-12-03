package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.List;

/** Lignes et taxes d'une préfacture ; sous-total et total en découlent. */
public record DetailPrefacture(List<LignePrefacture> lignes, List<LigneTaxe> taxes) {

    public DetailPrefacture {
        lignes = List.copyOf(lignes);
        taxes = List.copyOf(taxes);
    }

    public Montant sousTotal() {
        return lignes.stream().map(LignePrefacture::montant).reduce(Montant.ZERO, Montant::plus);
    }

    public Montant total() {
        return taxes.stream().map(LigneTaxe::montant).reduce(sousTotal(), Montant::plus);
    }
}
