package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Options d'un lot de reprise, choisies au dépôt et valables pour toutes ses lignes : activation de ce qui est repris (recettes,
 * VF-29) et date d'ouverture des données reprises (inventaire, VF-64 ; absente : le jour de l'application). Une cible ignore celles
 * qui ne la concernent pas.
 */
public record OptionsRepriseVue(boolean activer, Optional<LocalDate> dateOuverture) {

    public static final OptionsRepriseVue AUCUNE = new OptionsRepriseVue(false, Optional.empty());

    public OptionsRepriseVue {
        Objects.requireNonNull(dateOuverture, "dateOuverture");
    }
}
