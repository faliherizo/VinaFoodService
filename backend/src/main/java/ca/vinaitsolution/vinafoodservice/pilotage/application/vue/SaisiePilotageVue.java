package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Saisie tracée lue par la détection (EF-63) : nature, clé de la donnée saisie, jour concerné, valeur, auteur et instant. */
public record SaisiePilotageVue(String nature, String objet, Optional<LocalDate> jour, Optional<BigDecimal> valeur, Acteur auteur,
                                Instant le) {

    public SaisiePilotageVue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }
}
