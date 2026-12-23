package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Permissions d'un utilisateur pour la requête en cours (MT-07, ADR 0007) : celles détenues sur tout le tenant, et celles
 * détenues seulement sur certaines installations ; et son rattachement, exclusif : non résolu tant que son appartenance n'a pas été
 * lue, aucune organisation partenaire (donneur d'ordre, posé une fois l'appartenance lue), un fournisseur (ADR 0139) ou un
 * prestataire (ADR 0195), résolu en base à chaque requête comme le reste, jamais lu du jeton.
 */
public record PermissionsEffectivesVue(Set<String> toutLeTenant, Map<String, Set<UUID>> parInstallation, Rattachement rattachement) {

    /** Organisation partenaire à laquelle l'utilisateur appartient : une seule, aucune, ou pas encore lue. */
    public sealed interface Rattachement {

        /** Appartenance non lue (utilisateur inconnu ou inactif, jeton de la plateforme, permissions non résolues) : ne vaut rien. */
        record NonResolu() implements Rattachement {
        }

        /** Appartenance lue, aucune organisation partenaire : le donneur d'ordre. */
        record Aucun() implements Rattachement {
        }

        /** Organisation partenaire de nature fournisseur. */
        record Fournisseur(UUID organisation) implements Rattachement {

            public Fournisseur {
                Objects.requireNonNull(organisation, "organisation");
            }
        }

        /** Toute autre organisation partenaire : un prestataire. */
        record Prestataire(UUID organisation) implements Rattachement {

            public Prestataire {
                Objects.requireNonNull(organisation, "organisation");
            }
        }
    }

    public PermissionsEffectivesVue {
        toutLeTenant = Set.copyOf(toutLeTenant);
        parInstallation = Map.copyOf(parInstallation);
        Objects.requireNonNull(rattachement, "rattachement");
    }

    /** Permissions dont l'appartenance n'est pas encore lue : rattachement {@link Rattachement.NonResolu}. */
    public PermissionsEffectivesVue(Set<String> toutLeTenant, Map<String, Set<UUID>> parInstallation) {
        this(toutLeTenant, parInstallation, new Rattachement.NonResolu());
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
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)), rattachement);
    }

    /**
     * Mêmes permissions, chacune ne valant plus que sur {@code sites} (portée d'organisation, ADR 0101) : tout le tenant devient
     * {@code sites}, certaines installations deviennent leur intersection avec {@code sites}. La permission reste détenue.
     */
    public PermissionsEffectivesVue restreintesA(Set<UUID> sites) {
        return new PermissionsEffectivesVue(Set.of(), toutesPortees().stream().collect(Collectors.toMap(permission -> permission,
                permission -> installationsAutorisees(permission).map(installations -> installations.stream()
                        .filter(sites::contains).collect(Collectors.toSet())).orElseGet(() -> Set.copyOf(sites)))), rattachement);
    }

    /** Mêmes permissions, l'appartenance étant lue et vide : l'utilisateur n'appartient à aucune organisation partenaire. */
    public PermissionsEffectivesVue duDonneurDOrdre() {
        return new PermissionsEffectivesVue(toutLeTenant, parInstallation, new Rattachement.Aucun());
    }

    /** Mêmes permissions, l'utilisateur étant rattaché à ce fournisseur (organisation partenaire de nature fournisseur). */
    public PermissionsEffectivesVue rattacheesAuFournisseur(UUID organisation) {
        return new PermissionsEffectivesVue(toutLeTenant, parInstallation, new Rattachement.Fournisseur(organisation));
    }

    /** Mêmes permissions, l'utilisateur étant rattaché à ce prestataire (toute organisation partenaire qui n'est pas un fournisseur). */
    public PermissionsEffectivesVue rattacheesAuPrestataire(UUID organisation) {
        return new PermissionsEffectivesVue(toutLeTenant, parInstallation, new Rattachement.Prestataire(organisation));
    }

    /** Fournisseur auquel l'utilisateur est rattaché (ADR 0139) ; vide pour le donneur d'ordre et pour un prestataire. */
    public Optional<UUID> fournisseur() {
        return rattachement instanceof Rattachement.Fournisseur(UUID organisation) ? Optional.of(organisation) : Optional.empty();
    }

    /**
     * Part du budget qu'il lit (ADR 0195) : le site entier pour le donneur d'ordre (appartenance lue et vide), la part de son
     * prestataire, aucune pour un fournisseur ou une appartenance non résolue.
     */
    public PartBudget partBudget() {
        return switch (rattachement) {
            case Rattachement.Aucun aucun -> new PartBudget.SiteEntier();
            case Rattachement.Prestataire(UUID organisation) -> new PartBudget.DuPrestataire(organisation);
            case Rattachement.Fournisseur fournisseur -> new PartBudget.Aucune();
            case Rattachement.NonResolu nonResolu -> new PartBudget.Aucune();
        };
    }

    /** Vide : la permission vaut pour tout le tenant ; sinon, les seules installations où elle vaut. */
    public Optional<Set<UUID>> installationsAutorisees(String permission) {
        return toutLeTenant.contains(permission) ? Optional.empty()
                : Optional.of(parInstallation.getOrDefault(permission, Set.of()));
    }
}
