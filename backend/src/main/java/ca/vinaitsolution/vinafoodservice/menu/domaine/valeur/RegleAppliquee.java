package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Règle active, telle que le contrôle d'un cycle l'applique : sa stratégie, ses paramètres, sa sévérité et sa portée (un type de
 * site, VF-90 ; absente : tous les sites).
 */
public record RegleAppliquee(RegleId id, CodeStrategie strategie, ParametresRegle parametres, Severite severite,
                             Optional<TypeSiteId> portee) {

    public RegleAppliquee {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(severite, "severite");
        Objects.requireNonNull(portee, "portee");
    }

    /** Règle qui vaut pour tous les sites. */
    public RegleAppliquee(RegleId id, CodeStrategie strategie, ParametresRegle parametres, Severite severite) {
        this(id, strategie, parametres, severite, Optional.empty());
    }

    /** La règle vaut-elle pour un site de ce type ? Sans portée, oui ; un site sans type ne reçoit que les règles sans portée. */
    public boolean vise(Optional<TypeSiteId> typeSite) {
        return portee.isEmpty() || portee.equals(typeSite);
    }
}
