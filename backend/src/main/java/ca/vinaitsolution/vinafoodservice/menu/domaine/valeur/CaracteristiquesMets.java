package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce que les règles de composition savent d'un mets : son type de plat (absent : le mets n'a plus de version active), ses familles
 * et l'intervalle de son coût par portion au site (absent : coût partiel, type sans bornes ou coût non lu).
 */
public record CaracteristiquesMets(Optional<TypePlatId> typePlat, FamillesDuMets familles, Optional<IntervalleMets> intervalle) {

    public static final CaracteristiquesMets INCONNU = new CaracteristiquesMets(Optional.empty(), FamillesDuMets.AUCUNE,
            Optional.empty());

    public CaracteristiquesMets {
        Objects.requireNonNull(typePlat, "typePlat");
        Objects.requireNonNull(familles, "familles");
        Objects.requireNonNull(intervalle, "intervalle");
    }

    public boolean estPlusCher() {
        return intervalle.filter(IntervalleMets.PLUS_CHER::equals).isPresent();
    }

    public boolean estClasse() {
        return intervalle.isPresent();
    }
}
