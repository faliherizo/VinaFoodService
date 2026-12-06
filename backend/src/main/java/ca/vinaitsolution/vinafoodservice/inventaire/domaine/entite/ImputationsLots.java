package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;

import java.util.List;
import java.util.Objects;

/** Imputations aux lots d'un site écrites ensemble, par une même personne au même instant (ADR 0132) ; en ajout seul. */
public record ImputationsLots(Ecriture ecriture, List<ImputationLot> imputations) {

    public ImputationsLots {
        Objects.requireNonNull(ecriture, "ecriture");
        imputations = List.copyOf(imputations);
    }
}
