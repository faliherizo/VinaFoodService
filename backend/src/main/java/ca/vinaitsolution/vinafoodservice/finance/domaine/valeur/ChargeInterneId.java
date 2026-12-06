package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une charge interne inscrite au site bénéficiaire (VF-23). */
public record ChargeInterneId(UUID valeur) {

    public ChargeInterneId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
