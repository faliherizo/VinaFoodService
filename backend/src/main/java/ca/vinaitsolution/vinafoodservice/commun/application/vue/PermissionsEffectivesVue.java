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
 * détenues seulement sur certaines installations ; et le fournisseur (ADR 0139) ou le prestataire (ADR 0195) auquel l'utilisateur est
 * rattaché, s'il l'est, résolus en base à chaque requête comme le reste, jamais lus du jeton.
 */
public record PermissionsEffectivesVue(Set<String> toutLeTenant, Map<String, Set<UUID>> parInstallation, Optional<UUID> fournisseur,
                                       Optional<UUID> prestataire) {

    public PermissionsEffectivesVue {
        toutLeTenant = Set.copyOf(toutLeTenant);
        parInstallation = Map.copyOf(parInstallation);
        fournisseur = fournisseur == null ? Optional.empty() : fournisseur;
        prestataire = prestataire == null ? Optional.empty() : prestataire;
    }

    /** Permissions d'un utilisateur qui n'est rattaché à aucun prestataire. */
    public PermissionsEffectivesVue(Set<String> toutLeTenant, Map<String, Set<UUID>> parInstallation, Optional<UUID> fournisseur) {
        this(toutLeTenant, parInstallation, fournisseur, Optional.empty());
    }

    /** Permissions d'un utilisateur qui n'est rattaché à aucune organisation partenaire. */
    public PermissionsEffectivesVue(Set<String> toutLeTenant, Map<String, Set<UUID>> parInstallation) {
        this(toutLeTenant, parInstallation, Optional.empty(), Optional.empty());
    }

    public static PermissionsEffectivesVue aucune() {
        return new PermissionsEffectivesVue(Set.of(), Map.of());
    }

    /** Permissions accordées, quelle que soit la portée : autorisent l'appel de la route. */
    public Set<String> toutesPortees() {
        return Stream.concat(toutLeTenant.stream(), parInstallation.keySet().stream()).collect(Collectors.toSet());
    }

    /** La permission est accordée, quelle que soit sa portée, fût-ce sur aucun site. */
    public boolean detient(String permission) {
        return toutLeTenant.contains(permission) || parInstallation.containsKey(permission);
    }

    /** Mêmes permissions, sans celles que ce prédicat retire (ex. celles d'un module désactivé, MT-10 a), quelle que soit la portée. */
    public PermissionsEffectivesVue sans(Predicate<String> estRetiree) {
        return new PermissionsEffectivesVue(toutLeTenant.stream().filter(estRetiree.negate()).collect(Collectors.toSet()),
                parInstallation.entrySet().stream().filter(entree -> !estRetiree.test(entree.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)), fournisseur, prestataire);
    }

    /**
     * Mêmes permissions, chacune ne valant plus que sur {@code sites} (portée d'organisation, ADR 0101) : tout le tenant devient
     * {@code sites}, certaines installations deviennent leur intersection avec {@code sites}. La permission reste détenue.
     */
    public PermissionsEffectivesVue restreintesA(Set<UUID> sites) {
        return new PermissionsEffectivesVue(Set.of(), toutesPortees().stream().collect(Collectors.toMap(permission -> permission,
                permission -> installationsAutorisees(permission).map(installations -> installations.stream()
                        .filter(sites::contains).collect(Collectors.toSet())).orElseGet(() -> Set.copyOf(sites)))), fournisseur, prestataire);
    }

    /** Mêmes permissions, l'utilisateur étant rattaché à ce fournisseur (organisation partenaire de nature fournisseur). */
    public PermissionsEffectivesVue rattacheesAuFournisseur(UUID organisation) {
        return new PermissionsEffectivesVue(toutLeTenant, parInstallation, Optional.of(organisation), prestataire);
    }

    /**
     * Mêmes permissions, l'utilisateur étant rattaché à ce prestataire (toute organisation partenaire qui n'est pas un fournisseur) :
     * les lectures du budget se limitent à sa part (ADR 0195).
     */
    public PermissionsEffectivesVue rattacheesAuPrestataire(UUID organisation) {
        return new PermissionsEffectivesVue(toutLeTenant, parInstallation, fournisseur, Optional.of(organisation));
    }

    /** Vide : la permission vaut pour tout le tenant ; sinon, les seules installations où elle vaut. */
    public Optional<Set<UUID>> installationsAutorisees(String permission) {
        return toutLeTenant.contains(permission) ? Optional.empty()
                : Optional.of(parInstallation.getOrDefault(permission, Set.of()));
    }
}
