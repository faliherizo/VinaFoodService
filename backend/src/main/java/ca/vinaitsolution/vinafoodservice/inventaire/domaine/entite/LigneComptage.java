package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;

import java.util.Objects;
import java.util.Optional;

/** Ligne d'une prise : une denrée à compter, son dernier compte, et l'écart constaté à ce compte (compté − théorique d'alors). */
public record LigneComptage(DenreeId denree, Optional<Comptage> comptage, Optional<Ecart> ecartConstate) {

    public LigneComptage {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(comptage, "comptage");
        Objects.requireNonNull(ecartConstate, "ecartConstate");
    }

    public static LigneComptage aCompter(DenreeId denree) {
        return new LigneComptage(denree, Optional.empty(), Optional.empty());
    }

    public boolean estComptee() {
        return comptage.isPresent();
    }

    /** Comptée hors seuil sans confirmation (EF-63). */
    public boolean estAConfirmer() {
        return comptage.filter(compte -> !compte.estConfirme()).isPresent();
    }
}
