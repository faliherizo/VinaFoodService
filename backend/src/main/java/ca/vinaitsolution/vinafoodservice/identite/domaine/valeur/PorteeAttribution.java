package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Portée d'une attribution : tout le tenant, ou une seule installation (référence logique au module organisation). */
public record PorteeAttribution(Optional<UUID> installation) {

    public PorteeAttribution {
        Objects.requireNonNull(installation, "installation");
    }

    public static PorteeAttribution toutLeTenant() {
        return new PorteeAttribution(Optional.empty());
    }

    public static PorteeAttribution installation(UUID installation) {
        return new PorteeAttribution(Optional.of(installation));
    }

    public boolean estToutLeTenant() {
        return installation.isEmpty();
    }
}
