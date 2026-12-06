package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Saisie publiée aux autres modules (EF-63) : nature, objet, jour concerné, valeur, auteur (sujet stable) et instant. */
public record SaisiePublieeVue(String nature, String objet, Optional<LocalDate> jour, Optional<BigDecimal> valeur, Acteur auteur,
                               Instant le) {

    public SaisiePublieeVue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }
}
