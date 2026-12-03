package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

/**
 * Socle (modules jamais désactivables) et dépendances entre modules (MT-10 a, ADR 0019) : données de configuration de la plateforme,
 * jamais écrites dans le code.
 */
@ConfigurationProperties("vinafood.modules")
public record ProprietesModules(List<String> socle, Map<String, List<String>> dependances) {

    public ProprietesModules {
        socle = socle == null ? List.of() : List.copyOf(socle);
        dependances = dependances == null ? Map.of() : Map.copyOf(dependances);
    }
}
