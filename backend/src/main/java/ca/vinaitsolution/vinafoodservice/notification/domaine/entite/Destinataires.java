package ca.vinaitsolution.vinafoodservice.notification.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Destinataires désignés par le tenant, par type de notification (MT-08 a, règle 1) : au plus {@value #MAXIMUM} par type. */
public record Destinataires(LocataireId locataire, Map<TypeNotification, Set<AdresseCourriel>> parType) {

    public static final int MAXIMUM = 20;

    public Destinataires {
        Objects.requireNonNull(locataire, "locataire");
        parType = Map.copyOf(parType);
        if (parType.values().stream().anyMatch(adresses -> adresses.size() > MAXIMUM)) {
            throw new IllegalArgumentException("trop de destinataires");
        }
    }

    public static Destinataires aucun(LocataireId locataire) {
        return new Destinataires(locataire, Map.of());
    }

    public Set<AdresseCourriel> pour(TypeNotification type) {
        return Set.copyOf(parType.getOrDefault(type, Set.of()));
    }
}
