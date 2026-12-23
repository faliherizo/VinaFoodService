package ca.vinaitsolution.vinafoodservice.incident.infrastructure.proprietes;

import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Règles de détection de la plateforme (ADR 0196), appliquées tant que le tenant n'a pas fixé les siennes : échecs d'authentification
 * et exports, chacun un seuil et une fenêtre.
 */
@ConfigurationProperties("vinafood.securite.detection")
public record ProprietesDetection(Regle echecsAuthentification, Regle exports) {

    /** Seuil et fenêtre d'une règle. */
    public record Regle(int seuil, Duration fenetre) {

        RegleDetection valeur() {
            return new RegleDetection(seuil, fenetre);
        }
    }

    public ParametresDetection.Reglages reglages() {
        return new ParametresDetection.Reglages(echecsAuthentification.valeur(), exports.valeur());
    }
}
