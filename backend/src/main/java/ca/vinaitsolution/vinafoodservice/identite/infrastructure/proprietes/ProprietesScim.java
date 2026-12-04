package ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Objects;

/**
 * Point SCIM (ADR 0111) : quota de requêtes par tenant, en fenêtre glissante, propre à chaque instance de l'API. 300 par minute par
 * défaut : un cycle initial d'Entra sur 10 000 comptes s'étale sur une heure au plus, et un client qui s'emballe ne prive pas les
 * autres tenants.
 */
@ConfigurationProperties("vinafood.scim")
public record ProprietesScim(Quota parTenant) {

    public ProprietesScim {
        parTenant = Objects.requireNonNullElse(parTenant, new Quota(300, Duration.ofMinutes(1)));
    }

    /** Demandes permises dans une fenêtre glissante. */
    public record Quota(int maximum, Duration fenetre) {
    }
}
