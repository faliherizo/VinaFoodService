package ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * Coffre des secrets des connecteurs (VF-61, ADR 0188) : {@code local} (variable d'environnement JSON, poste et essais) ou {@code aws}
 * (Secrets Manager, lu à chaud) ; pour AWS, préfixe des noms de l'environnement, région et point d'accès déclaré (essais seulement).
 * Garde d'une lecture en mémoire (5 min par défaut ; zéro : relu à chaque usage) et délai minimal entre deux relectures provoquées
 * par une signature entrante refusée (30 s par défaut).
 */
@ConfigurationProperties("vinafood.echanges.coffre")
public record ProprietesCoffreSecrets(Type type, String prefixe, String region, URI pointAcces, Duration garde,
                                      Duration relectureMinimale) {

    /** Implémentations offertes du coffre. */
    public enum Type { LOCAL, AWS }

    public ProprietesCoffreSecrets {
        type = type == null ? Type.LOCAL : type;
        prefixe = prefixe == null ? "" : prefixe.strip();
        region = region == null || region.isBlank() ? "ca-central-1" : region.strip();
        garde = garde == null ? Duration.ofMinutes(5) : garde;
        relectureMinimale = relectureMinimale == null ? Duration.ofSeconds(30) : relectureMinimale;
    }

    /** Point d'accès de Secrets Manager déclaré (doublure locale des essais) ; absent : celui de la région. */
    public Optional<URI> pointAccesDeclare() {
        return Optional.ofNullable(pointAcces);
    }
}
