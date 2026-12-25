package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/**
 * Type de site : valeur du catalogue que le tenant désigne pour les types de site, tenu par le module organisation (ADR 0005) ;
 * référence logique, jamais nommée par le logiciel.
 */
public record TypeSiteId(UUID valeur) {

    public TypeSiteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
