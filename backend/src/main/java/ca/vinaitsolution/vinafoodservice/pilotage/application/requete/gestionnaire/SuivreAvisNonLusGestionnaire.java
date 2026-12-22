package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.SuivreAvisNonLusRequete;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Ouvre le flux de mes avis non lus (VF-77, ADR 0194) : le destinataire est le sujet de la session, jamais un paramètre ; le flux
 * se termine à l'expiration du jeton, et au plus tard {@link #DUREE_MAXIMALE} après son ouverture (le client se reconnecte alors avec
 * son jeton du moment).
 */
public class SuivreAvisNonLusGestionnaire {

    public static final Duration DUREE_MAXIMALE = Duration.ofMinutes(15);

    private final FluxAvisNonLus flux;
    private final Horloge horloge;

    public SuivreAvisNonLusGestionnaire(FluxAvisNonLus flux, Horloge horloge) {
        this.flux = Objects.requireNonNull(flux, "flux");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** @return vide si la limite de flux est atteinte */
    public Optional<FluxAvisNonLus.Abonnement> traiter(SuivreAvisNonLusRequete requete, FluxAvisNonLus.Recepteur recepteur) {
        Instant plafond = horloge.maintenant().plus(DUREE_MAXIMALE);
        Instant fin = requete.expiration().filter(expiration -> expiration.isBefore(plafond)).orElse(plafond);
        return flux.ouvrir(requete.locataire(), requete.lecteur().sujet(), fin, recepteur);
    }
}
