package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Permissions d'un utilisateur pour la requête en cours (MT-07, ADR 0007) : celles détenues sur tout le tenant, et celles
 * détenues seulement sur certaines installations.
 */
public record PermissionsEffectivesVue(Set<String> toutLeTenant, Map<String, Set<UUID>> parInstallation) {

    public PermissionsEffectivesVue {
        toutLeTenant = Set.copyOf(toutLeTenant);
        parInstallation = Map.copyOf(parInstallation);
    }

    public static PermissionsEffectivesVue aucune() {
        return new PermissionsEffectivesVue(Set.of(), Map.of());
    }

    /** Permissions accordées, quelle que soit la portée : autorisent l'appel de la route. */
    public Set<String> toutesPortees() {
        return Stream.concat(toutLeTenant.stream(), parInstallation.keySet().stream()).collect(Collectors.toSet());
    }

    /** Mêmes permissions, sans celles que ce prédicat retire (ex. celles d'un module désactivé, MT-10 a), quelle que soit la portée. */
    public PermissionsEffectivesVue sans(Predicate<String> estRetiree) {
        return new PermissionsEffectivesVue(toutLeTenant.stream().filter(estRetiree.negate()).collect(Collectors.toSet()),
                parInstallation.entrySet().stream().filter(entree -> !estRetiree.test(entree.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    /**
     * Mêmes permissions, chacune ne valant plus que sur {@code sites} (portée d'organisation, ADR 0101) : tout le tenant devient
     * {@code sites}, certaines installations deviennent leur intersection avec {@code sites}. La permission reste détenue.
     */
    public PermissionsEffectivesVue restreintesA(Set<UUID> sites) {
        return new PermissionsEffectivesVue(Set.of(), toutesPortees().stream().collect(Collectors.toMap(permission -> permission,
                permission -> installationsAutorisees(permission).map(installations -> installations.stream()
                        .filter(sites::contains).collect(Collectors.toSet())).orElseGet(() -> Set.copyOf(sites)))));
    }

    /** Vide : la permission vaut pour tout le tenant ; sinon, les seules installations où elle vaut. */
    public Optional<Set<UUID>> installationsAutorisees(String permission) {
        return toutLeTenant.contains(permission) ? Optional.empty()
                : Optional.of(parInstallation.getOrDefault(permission, Set.of()));
    }
}
