package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Issue d'un échange demandé par l'administrateur (tirage, essai) : type, issue, code stable, liste chargée le cas échéant, et
 * collections du profil OData absentes des métadonnées (essai du connecteur comptable, VF-47).
 */
public record ResultatEchangeVue(String type, String resultat, Optional<String> code, Optional<ListePrixAppliqueeVue> liste,
                                 List<String> absentes) {

    public ResultatEchangeVue(String type, String resultat, Optional<String> code, Optional<ListePrixAppliqueeVue> liste) {
        this(type, resultat, code, liste, List.of());
    }

    public ResultatEchangeVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(liste, "liste");
        absentes = List.copyOf(absentes);
    }
}
