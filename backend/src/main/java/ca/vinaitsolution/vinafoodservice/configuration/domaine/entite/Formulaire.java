package ca.vinaitsolution.vinafoodservice.configuration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.AucunBrouillon;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.PublicationParAuteur;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.Signature;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.VersionFormulaire;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Formulaire d'événement du tenant (MT-06 b, règles 1 à 3) : code, libellés et versions ; seul le brouillon courant se rédige, une
 * version publiée est immuable, et la publication revient à une autre personne que l'auteur du brouillon.
 */
public final class Formulaire {

    private static final Pattern CODE = Pattern.compile("[a-z0-9-]{1,40}");

    private final Identite identite;
    private final Map<String, String> libelles;
    private final List<VersionFormulaire> versions;

    /** Identifiant, tenant et code du formulaire. */
    public record Identite(FormulaireId id, LocataireId locataire, String code) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            if (!estCodeValide(Objects.requireNonNull(code, "code"))) {
                throw new IllegalArgumentException("code de formulaire invalide");
            }
        }
    }

    public Formulaire(Identite identite, Map<String, String> libelles, List<VersionFormulaire> versions) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.libelles = Map.copyOf(libelles);
        this.versions = new ArrayList<>(versions);
        if (this.versions.isEmpty()) {
            throw new IllegalArgumentException("un formulaire a au moins une version");
        }
    }

    public static boolean estCodeValide(String code) {
        return CODE.matcher(code).matches();
    }

    /** Création : version 1 en brouillon. */
    public static Formulaire creer(Identite identite, Map<String, String> libelles, List<ChampFormulaire> champs, Signature redaction) {
        return new Formulaire(identite, libelles, List.of(new VersionFormulaire(1, champs, redaction, Optional.empty())));
    }

    /** Remplace le brouillon courant, ou ouvre la version suivante si la dernière est publiée. */
    public void rediger(List<ChampFormulaire> champs, Signature redaction) {
        VersionFormulaire derniere = derniere();
        if (derniere.estPubliee()) {
            versions.add(new VersionFormulaire(derniere.numero() + 1, champs, redaction, Optional.empty()));
        } else {
            versions.set(versions.size() - 1, new VersionFormulaire(derniere.numero(), champs, redaction, Optional.empty()));
        }
    }

    /** Publie le brouillon courant : par une autre personne que son auteur. */
    public void publier(Signature publication) {
        VersionFormulaire derniere = derniere();
        if (derniere.estPubliee()) {
            throw new AucunBrouillon();
        }
        if (derniere.redaction().acteur().equals(publication.acteur())) {
            throw new PublicationParAuteur();
        }
        versions.set(versions.size() - 1, new VersionFormulaire(derniere.numero(), derniere.champs(), derniere.redaction(),
                Optional.of(publication)));
    }

    /** Dernière version publiée, seule utilisée pour la saisie. */
    public Optional<VersionFormulaire> versionPubliee() {
        return versions.reversed().stream().filter(VersionFormulaire::estPubliee).findFirst();
    }

    public Optional<VersionFormulaire> version(int numero) {
        return versions.stream().filter(version -> version.numero() == numero).findFirst();
    }

    private VersionFormulaire derniere() {
        return versions.getLast();
    }

    public FormulaireId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Identite identite() {
        return identite;
    }

    public Map<String, String> libelles() {
        return libelles;
    }

    public List<VersionFormulaire> versions() {
        return List.copyOf(versions);
    }
}
