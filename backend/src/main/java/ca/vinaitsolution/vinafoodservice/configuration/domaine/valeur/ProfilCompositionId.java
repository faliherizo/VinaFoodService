package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un profil de composition du tableau de bord (VF-52). */
public record ProfilCompositionId(UUID valeur) {

    public ProfilCompositionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
