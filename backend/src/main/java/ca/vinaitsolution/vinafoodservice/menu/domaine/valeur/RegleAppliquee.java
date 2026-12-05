package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;

/** Règle active, telle que le contrôle d'un cycle l'applique : sa stratégie, ses paramètres et sa sévérité. */
public record RegleAppliquee(RegleId id, CodeStrategie strategie, ParametresRegle parametres, Severite severite) {

    public RegleAppliquee {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(severite, "severite");
    }
}
