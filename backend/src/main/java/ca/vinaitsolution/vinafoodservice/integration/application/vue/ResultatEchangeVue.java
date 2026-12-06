package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Issue d'un échange demandé par l'administrateur (tirage, essai) : type, issue, code stable et liste chargée, le cas échéant. */
public record ResultatEchangeVue(String type, String resultat, Optional<String> code, Optional<ListePrixAppliqueeVue> liste) {

    public ResultatEchangeVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(liste, "liste");
    }
}
