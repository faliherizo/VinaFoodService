package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record NotificationId(UUID valeur) {

    public NotificationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
