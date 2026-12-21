package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsLocalAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Secrets des connecteurs des essais d'adaptateurs : coffre local, garde et relecture par défaut, horloge fixe. Secrets FICTIFS. */
public final class SecretsEssai {

    public static final SecretsConnecteurs.Reglages REGLAGES = new SecretsConnecteurs.Reglages(Duration.ofMinutes(5),
            Duration.ofSeconds(30));

    private SecretsEssai() {
    }

    public static SecretsConnecteurs locaux(Map<String, String> secrets) {
        return new SecretsConnecteurs(new CoffreSecretsLocalAdaptateur(secrets), new HorlogeReglable(Instant.parse("2026-12-20T12:00:00Z")),
                REGLAGES);
    }
}
