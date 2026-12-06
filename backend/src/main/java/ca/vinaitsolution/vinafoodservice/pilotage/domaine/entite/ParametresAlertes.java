package ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Paramètres des alertes du tenant (EF-47, ADR 0149, ADR 0005) : pour chaque type d'alerte du logiciel, son activation et son seuil ;
 * les niveaux critiques des denrées, pour un site ou pour tous. Versionnés (ADR 0040) ; sans paramètres enregistrés, chaque type est
 * actif à son seuil par défaut et aucun niveau critique n'est fixé, à la version 0.
 */
public final class ParametresAlertes {

    public static final int NIVEAUX_MAX = 500;
    public static final String TYPE_EN_DOUBLE = "pilotage.alertes.type-en-double";
    public static final String NIVEAUX_TROP_NOMBREUX = "pilotage.alertes.niveaux-trop-nombreux";
    public static final String NIVEAU_EN_DOUBLE = "pilotage.alertes.niveau-en-double";

    private final LocataireId locataire;
    private Configuration configuration;
    private Revision revision;

    /**
     * Réglages (un au plus par type ; un type omis garde son réglage par défaut) et niveaux critiques (au plus {@value #NIVEAUX_MAX},
     * un seul par denrée et par site).
     */
    public record Configuration(Map<TypeAlerte, ReglageAlerte> reglages, List<NiveauCritique> niveaux) {

        public Configuration {
            EnumMap<TypeAlerte, ReglageAlerte> complets = new EnumMap<>(TypeAlerte.class);
            Arrays.stream(TypeAlerte.values()).forEach(type -> complets.put(type, type.reglageParDefaut()));
            complets.putAll(reglages);
            reglages = Map.copyOf(complets);
            niveaux = List.copyOf(niveaux);
        }

        /**
         * Configuration saisie, contrôlée en entier.
         *
         * @throws ValidationEchouee si un type est réglé deux fois, si les niveaux sont trop nombreux ou en double
         */
        public static Configuration saisie(List<ReglageAlerte> reglages, List<NiveauCritique> niveaux) {
            if (reglages.stream().map(ReglageAlerte::type).distinct().count() != reglages.size()) {
                throw ValidationEchouee.surLeChamp("reglages", TYPE_EN_DOUBLE);
            }
            if (niveaux.size() > NIVEAUX_MAX) {
                throw ValidationEchouee.surLeChamp("niveaux", NIVEAUX_TROP_NOMBREUX);
            }
            Set<String> vus = new HashSet<>();
            if (!niveaux.stream().allMatch(niveau -> vus.add(niveau.denree() + "/" + niveau.site().map(UUID::toString).orElse("*")))) {
                throw ValidationEchouee.surLeChamp("niveaux", NIVEAU_EN_DOUBLE);
            }
            return new Configuration(reglages.stream().collect(Collectors.toMap(ReglageAlerte::type, reglage -> reglage)), niveaux);
        }

        public static Configuration parDefaut() {
            return new Configuration(Map.of(), List.of());
        }
    }

    public ParametresAlertes(LocataireId locataire, Configuration configuration, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresAlertes parDefaut(LocataireId locataire) {
        return new ParametresAlertes(locataire, Configuration.parDefaut(),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace la configuration sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Configuration nouvelle, Modification modification) {
        revision = revision.succeder(modification);
        configuration = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public ReglageAlerte reglage(TypeAlerte type) {
        return configuration.reglages().get(type);
    }

    /** Réglages des types du logiciel, dans l'ordre du catalogue. */
    public List<ReglageAlerte> reglages() {
        return Arrays.stream(TypeAlerte.values()).map(this::reglage).toList();
    }

    /** Niveaux critiques par denrée valant pour ce site : celui du site l'emporte sur celui de tous les sites. */
    public Map<UUID, BigDecimal> niveauxDuSite(UUID site) {
        return configuration.niveaux().stream().filter(niveau -> niveau.vautPour(site))
                .sorted(Comparator.comparing(niveau -> niveau.site().isPresent()))
                .collect(Collectors.toMap(NiveauCritique::denree, NiveauCritique::quantite, (general, duSite) -> duSite));
    }

    public Configuration configuration() {
        return configuration;
    }

    public List<NiveauCritique> niveaux() {
        return configuration.niveaux();
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Revision revision() {
        return revision;
    }
}
