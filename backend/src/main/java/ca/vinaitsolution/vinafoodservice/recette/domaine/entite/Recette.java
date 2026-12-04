package ca.vinaitsolution.vinafoodservice.recette.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.AucuneVersionActive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.BrouillonAbsent;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.BrouillonDejaOuvert;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PlafondVersionsAtteint;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.VersionIncomplete;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TypePlatId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Recette d'un mets du bottin du tenant (EF-01, ADR 0113) : le mets est unique dans le tenant ; ses versions numérotées comptent
 * au plus une version active et au plus un brouillon. Immuable : chaque commande, préparée sur la version d'agrégat lue
 * (ADR 0040), rend la recette suivante.
 */
public final class Recette {

    public static final int VERSIONS_MAX = 99;

    private final Identite identite;
    private final Fiche fiche;
    private final List<VersionRecette> versions;
    private final Revision revision;

    /** Identifiant et tenant, fixés à la création. */
    public record Identite(RecetteId id, LocataireId locataire) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
        }
    }

    /** Mets et type de plat : ce que la commande « Modifier la fiche » change. */
    public record Fiche(NomMets nom, TypePlatId typePlat) {

        public Fiche {
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(typePlat, "typePlat");
        }
    }

    public Recette(Identite identite, Fiche fiche, List<VersionRecette> versions, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.fiche = Objects.requireNonNull(fiche, "fiche");
        this.versions = versions.stream().sorted(Comparator.comparingInt(VersionRecette::numero)).toList();
        this.revision = Objects.requireNonNull(revision, "revision");
        if (this.versions.isEmpty() || compter(VersionRecette::estActive) > 1 || compter(VersionRecette::estBrouillon) > 1) {
            throw new IllegalArgumentException("Une recette a au moins une version, au plus une active et un brouillon");
        }
    }

    /** Nouvelle recette : sa version 1 est un brouillon qui ne porte que les portions de base. */
    public static Recette nouvelle(Identite identite, Fiche fiche, Portions portionsBase, Revision initiale) {
        return new Recette(identite, fiche, List.of(VersionRecette.brouillon(1, ContenuVersion.initial(portionsBase), initiale.le())),
                initiale);
    }

    public Recette modifierFiche(Fiche nouvelle, Modification modification) {
        return new Recette(identite, Objects.requireNonNull(nouvelle, "fiche"), versions, revision.succeder(modification));
    }

    /** @throws BrouillonAbsent si la recette n'a pas de brouillon */
    public Recette modifierBrouillon(ContenuVersion contenu, Modification modification) {
        Revision suivante = revision.succeder(modification);
        VersionRecette brouillon = brouillon().orElseThrow(BrouillonAbsent::new);
        return avecVersions(remplacer(brouillon.numero(), version -> version.avecContenu(contenu)), suivante);
    }

    /**
     * Ouvre la version suivante en brouillon, copie de la version active.
     *
     * @throws BrouillonDejaOuvert    si un brouillon existe déjà
     * @throws AucuneVersionActive    si aucune version n'est active
     * @throws PlafondVersionsAtteint au-delà de {@value #VERSIONS_MAX} versions
     */
    public Recette ouvrirVersion(Modification modification) {
        Revision suivante = revision.succeder(modification);
        if (brouillon().isPresent()) {
            throw new BrouillonDejaOuvert();
        }
        VersionRecette active = versionActive().orElseThrow(AucuneVersionActive::new);
        if (versions.size() >= VERSIONS_MAX) {
            throw new PlafondVersionsAtteint();
        }
        List<VersionRecette> nouvelles = new ArrayList<>(versions);
        nouvelles.add(VersionRecette.brouillon(derniere().numero() + 1, active.contenu(), modification.le()));
        return avecVersions(nouvelles, suivante);
    }

    /**
     * Active le brouillon ; l'ancienne version active est remplacée au même instant.
     *
     * @throws BrouillonAbsent   si la recette n'a pas de brouillon
     * @throws VersionIncomplete si le brouillon n'a aucun ingrédient ou aucune étape
     */
    public Recette activerBrouillon(Modification modification) {
        Revision suivante = revision.succeder(modification);
        VersionRecette brouillon = brouillon().orElseThrow(BrouillonAbsent::new);
        if (!brouillon.contenu().estComplet()) {
            throw new VersionIncomplete();
        }
        List<VersionRecette> nouvelles = versions.stream()
                .map(version -> version.estActive() ? version.remplacee(modification.le()) : version)
                .map(version -> version.numero() == brouillon.numero() ? version.activee(modification.le()) : version).toList();
        return avecVersions(nouvelles, suivante);
    }

    public Optional<VersionRecette> versionActive() {
        return versions.stream().filter(VersionRecette::estActive).findFirst();
    }

    public Optional<VersionRecette> brouillon() {
        return versions.stream().filter(VersionRecette::estBrouillon).findFirst();
    }

    public Optional<VersionRecette> version(int numero) {
        return versions.stream().filter(version -> version.numero() == numero).findFirst();
    }

    public EtatRecette etat() {
        return EtatRecette.de(versionActive().map(VersionRecette::numero), brouillon().map(VersionRecette::numero));
    }

    private VersionRecette derniere() {
        return versions.getLast();
    }

    private List<VersionRecette> remplacer(int numero, UnaryOperator<VersionRecette> changement) {
        return versions.stream().map(version -> version.numero() == numero ? changement.apply(version) : version).toList();
    }

    private Recette avecVersions(List<VersionRecette> nouvelles, Revision suivante) {
        return new Recette(identite, fiche, nouvelles, suivante);
    }

    private long compter(Predicate<VersionRecette> condition) {
        return versions.stream().filter(condition).count();
    }

    public Identite identite() {
        return identite;
    }

    public RecetteId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Fiche fiche() {
        return fiche;
    }

    public List<VersionRecette> versions() {
        return versions;
    }

    public Revision revision() {
        return revision;
    }
}
