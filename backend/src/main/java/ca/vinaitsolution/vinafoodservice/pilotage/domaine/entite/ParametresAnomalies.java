package ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Paramètres de la détection d'anomalies du tenant (EF-63, ADR 0155, ADR 0005) : pour chaque type d'anomalie du logiciel, son
 * activation, son seuil et sa fenêtre. Versionnés (ADR 0040) ; sans paramètres enregistrés, chaque type est actif à ses valeurs
 * par défaut, à la version 0.
 */
public final class ParametresAnomalies {

    public static final String TYPE_EN_DOUBLE = "pilotage.anomalies.type-en-double";

    private final LocataireId locataire;
    private Map<TypeAnomalie, ReglageAnomalie> reglages;
    private Revision revision;

    public ParametresAnomalies(LocataireId locataire, Map<TypeAnomalie, ReglageAnomalie> reglages, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglages = complets(reglages);
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresAnomalies parDefaut(LocataireId locataire) {
        return new ParametresAnomalies(locataire, Map.of(), new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Réglages saisis, un au plus par type ; un type omis reprend son réglage par défaut.
     *
     * @throws ValidationEchouee si un type est réglé deux fois
     */
    public static Map<TypeAnomalie, ReglageAnomalie> saisis(List<ReglageAnomalie> reglages) {
        if (reglages.stream().map(ReglageAnomalie::type).distinct().count() != reglages.size()) {
            throw ValidationEchouee.surLeChamp("reglages", TYPE_EN_DOUBLE);
        }
        return reglages.stream().collect(Collectors.toMap(ReglageAnomalie::type, reglage -> reglage));
    }

    /**
     * Remplace les réglages sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Map<TypeAnomalie, ReglageAnomalie> nouveaux, Modification modification) {
        revision = revision.succeder(modification);
        reglages = complets(nouveaux);
    }

    public ReglageAnomalie reglage(TypeAnomalie type) {
        return reglages.get(type);
    }

    /** Réglages des types du logiciel, dans l'ordre du catalogue. */
    public List<ReglageAnomalie> reglages() {
        return Arrays.stream(TypeAnomalie.values()).map(this::reglage).toList();
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Revision revision() {
        return revision;
    }

    private static Map<TypeAnomalie, ReglageAnomalie> complets(Map<TypeAnomalie, ReglageAnomalie> reglages) {
        EnumMap<TypeAnomalie, ReglageAnomalie> complets = new EnumMap<>(TypeAnomalie.class);
        Arrays.stream(TypeAnomalie.values()).forEach(type -> complets.put(type, type.reglageParDefaut()));
        complets.putAll(reglages);
        return Map.copyOf(complets);
    }
}
