package ca.vinaitsolution.vinafoodservice.incident.infrastructure.proprietes;

import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Seuils de détection de la plateforme (ST-12 a, règle 1), appliqués tant que le tenant n'a pas fixé les siens. */
@ConfigurationProperties("vinafood.securite.detection")
public record ProprietesDetection(int seuil, Duration fenetre) {

    public SeuilsDetection seuils() {
        return new SeuilsDetection(seuil, fenetre);
    }
}
