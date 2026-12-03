package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CertificatAutorite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Annuaire Active Directory de l'organisme (DV-4.3, EF-30, ADR 0045) : donnée du tenant, modifiée sur la version lue (ADR 0040).
 * Le secret du compte de service n'en fait jamais partie : il est au coffre. Tant qu'il n'est pas configuré et actif, personne ne se
 * connecte par l'annuaire (refus par défaut).
 */
public final class ParametresAnnuaire {

    /** Révision de paramètres jamais enregistrés : version initiale, sans auteur. */
    static final Revision JAMAIS_ENREGISTRES = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    private final LocataireId locataire;
    private boolean estActif;
    private Optional<Configuration> configuration;
    private Revision revision;

    /** Ce qui permet de joindre l'annuaire et d'y trouver les personnes et leurs groupes. */
    public record Configuration(UrlAnnuaire url, Recherche recherche, NomDistinctif compteService, CertificatAutorite autorite) {

        public Configuration {
            Objects.requireNonNull(url, "url");
            Objects.requireNonNull(recherche, "recherche");
            Objects.requireNonNull(compteService, "compteService");
            Objects.requireNonNull(autorite, "autorite");
        }
    }

    /** Où chercher : base des personnes, attribut de l'identifiant de connexion, base des groupes. */
    public record Recherche(NomDistinctif basePersonnes, AttributAnnuaire attributIdentifiant, NomDistinctif baseGroupes) {

        public Recherche {
            Objects.requireNonNull(basePersonnes, "basePersonnes");
            Objects.requireNonNull(attributIdentifiant, "attributIdentifiant");
            Objects.requireNonNull(baseGroupes, "baseGroupes");
        }
    }

    public ParametresAnnuaire(LocataireId locataire, boolean estActif, Optional<Configuration> configuration, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.revision = Objects.requireNonNull(revision, "revision");
        this.estActif = estActif && configuration.isPresent();
    }

    public static ParametresAnnuaire initiaux(LocataireId locataire) {
        return new ParametresAnnuaire(locataire, false, Optional.empty(), JAMAIS_ENREGISTRES);
    }

    /** Nouvelle configuration et nouvel état, sur la version lue seulement. */
    public void configurer(Configuration nouvelle, boolean active, Modification modification) {
        Objects.requireNonNull(nouvelle, "nouvelle");
        revision = revision.succeder(modification);
        configuration = Optional.of(nouvelle);
        estActif = active;
    }

    /** Configuration utilisable pour une connexion : présente et active. */
    public Optional<Configuration> active() {
        return estActif ? configuration : Optional.empty();
    }

    public LocataireId locataire() {
        return locataire;
    }

    public boolean estActif() {
        return estActif;
    }

    public Optional<Configuration> configuration() {
        return configuration;
    }

    public Revision revision() {
        return revision;
    }
}
