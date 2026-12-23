package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Catalogue des modules fonctionnels déduit du code (ADR 0019) : chaque {@link ReglesAcces} appartient au module de son paquet
 * ({@code ca.vinaitsolution.vinafoodservice.<module>…}) et déclare ses permissions. Une permission n'appartient qu'à un module : sinon,
 * désactiver l'un retirerait aussi l'autre ; le démarrage est refusé.
 */
@Component
public class CatalogueModules {

    private static final String RACINE = "ca.vinaitsolution.vinafoodservice.";

    private final Map<String, String> moduleParPermission;
    private final Map<String, Set<String>> permissionsParModule;

    public CatalogueModules(List<ReglesAcces> regles) {
        Map<String, String> modules = new HashMap<>();
        regles.forEach(regle -> regle.permissions().forEach(permission -> {
            String module = module(regle);
            String deja = modules.putIfAbsent(permission, module);
            if (deja != null && !deja.equals(module)) {
                throw new IllegalStateException("Permission " + permission + " déclarée par les modules " + deja + " et " + module);
            }
        }));
        this.moduleParPermission = Map.copyOf(modules);
        this.permissionsParModule = modules.entrySet().stream().collect(Collectors.groupingBy(Map.Entry::getValue, TreeMap::new,
                Collectors.mapping(Map.Entry::getKey, Collectors.toUnmodifiableSet())));
    }

    /** Module qui déclare cette permission ; vide pour une permission inconnue (ex. {@code plateforme.*}). */
    public Optional<String> moduleDe(String permission) {
        return Optional.ofNullable(moduleParPermission.get(permission));
    }

    /** Modules qui déclarent au moins une permission, triés par code. */
    public Set<String> modules() {
        return permissionsParModule.keySet();
    }

    /** Premier segment sous la racine : toute règle d'accès vit dans {@code <racine>.<module>.infrastructure.securite}. */
    private static String module(ReglesAcces regle) {
        String reste = ClassUtils.getUserClass(regle).getPackageName().substring(RACINE.length());
        return reste.substring(0, reste.indexOf('.'));
    }
}
