package ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.EtatDemandeTraiteurChange;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.JournalDemandeComplet;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Demande de service de traiteur d'un résident (EF-57, BPMN P7) : machine à états du domaine. Chaque transition ajoute une étape au
 * journal de la demande (ajout seul) ; une transition que l'état n'admet pas est refusée par {@link TransitionInvalide}. Le
 * demandeur n'est connu que par son sujet : aucun nom n'est conservé (minimisation des renseignements personnels). Une adresse d'avis,
 * consentie par le résident, peut être portée tant que la demande n'est pas finale (ADR 0171) : chaque passage fait par une autre
 * personne vers un état avisé produit un {@link EtatDemandeTraiteurChange}, et l'adresse est effacée au passage à un état final.
 */
public final class DemandeTraiteur {

    /** Étapes au plus dans le journal d'une demande : la lecture du détail reste bornée. */
    public static final int ETAPES_MAX = 50;

    private final Identite identite;
    private Besoin besoin;
    private EtatDemandeTraiteur etat;
    private Optional<Acceptation> acceptation;
    private Optional<CourrielAvis> avis;
    private final List<Etape> etapes;
    private final List<EtatDemandeTraiteurChange> changements = new ArrayList<>();
    private final int etapesChargees;
    private final VersionAgregat versionChargee;

    /** Identifiant, tenant, site et demandeur : fixés au dépôt. */
    public record Identite(DemandeId id, LocataireId locataire, SiteId site, Acteur demandeur) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(demandeur, "demandeur");
        }
    }

    /** Proposition retenue et son coût estimé, figé à l'acceptation. */
    public record Acceptation(Proposition proposition, CoutEstime cout) {

        public Acceptation {
            Objects.requireNonNull(proposition, "proposition");
            Objects.requireNonNull(cout, "cout");
        }
    }

    /**
     * État courant, acceptation, adresse d'avis, journal des étapes (dans l'ordre) et version telle que chargée. Une demande finale ne
     * porte aucune adresse.
     */
    public record Etat(EtatDemandeTraiteur etat, Optional<Acceptation> acceptation, Optional<CourrielAvis> avis, List<Etape> etapes,
                       VersionAgregat version) {

        public Etat {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(acceptation, "acceptation");
            Objects.requireNonNull(avis, "avis");
            Objects.requireNonNull(version, "version");
            etapes = List.copyOf(etapes);
            if (etapes.isEmpty() || etapes.getLast().etat() != etat) {
                throw new IllegalArgumentException("Le journal doit finir sur l'état courant");
            }
            if (etat.estFinale() && avis.isPresent()) {
                throw new IllegalArgumentException("Une demande finale ne porte aucune adresse d'avis");
            }
        }
    }

    /** Demande chargée : toutes ses étapes sont déjà écrites. */
    public DemandeTraiteur(Identite identite, Besoin besoin, Etat etat) {
        this(identite, besoin, etat, etat.etapes().size());
    }

    private DemandeTraiteur(Identite identite, Besoin besoin, Etat etat, int etapesChargees) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.besoin = Objects.requireNonNull(besoin, "besoin");
        this.etat = etat.etat();
        this.acceptation = etat.acceptation();
        this.avis = etat.avis();
        this.etapes = new ArrayList<>(etat.etapes());
        this.etapesChargees = etapesChargees;
        this.versionChargee = etat.version();
    }

    /** Dépôt par le résident : la demande, neuve, est soumise à l'examen du chef. */
    public static DemandeTraiteur deposer(Identite identite, Besoin besoin, Instant le) {
        return new DemandeTraiteur(identite, besoin, new Etat(EtatDemandeTraiteur.SOUMISE, Optional.empty(), Optional.empty(),
                List.of(new Etape(EtatDemandeTraiteur.SOUMISE, identite.demandeur(), le, Optional.empty())), VersionAgregat.INITIALE), 0);
    }

    /** La demande vient-elle d'être déposée (aucune étape encore écrite) ? */
    public boolean estNeuve() {
        return etapesChargees == 0;
    }

    /** Le résident modifie sa demande encore en examen, ou répond à une demande de précision : elle revient à l'examen. */
    public void modifier(Besoin nouveau, Instant le) {
        exiger(etat.estModifiable());
        besoin = Objects.requireNonNull(nouveau, "nouveau");
        passer(EtatDemandeTraiteur.SOUMISE, identite.demandeur(), le, Optional.empty());
    }

    /** Le résident annule sa demande tant qu'elle n'est ni refusée ni servie. */
    public void annuler(Instant le) {
        exiger(etat.estAnnulable());
        passer(EtatDemandeTraiteur.ANNULEE, identite.demandeur(), le, Optional.empty());
    }

    /** Le chef accepte la demande soumise, avec sa proposition et son coût estimé ; un message au résident est facultatif. */
    public void accepter(Acceptation retenue, Acteur chef, Instant le, Optional<TexteBorne> message) {
        exiger(etat == EtatDemandeTraiteur.SOUMISE);
        acceptation = Optional.of(Objects.requireNonNull(retenue, "retenue"));
        passer(EtatDemandeTraiteur.ACCEPTEE, chef, le, message);
    }

    /** Le chef refuse, avec un motif, une demande soumise ou en attente d'une précision. */
    public void refuser(TexteBorne motif, Acteur chef, Instant le) {
        exiger(etat.estRefusable());
        passer(EtatDemandeTraiteur.REFUSEE, chef, le, Optional.of(motif));
    }

    /** Le chef demande une précision au résident sur une demande soumise. */
    public void demanderPrecision(TexteBorne precision, Acteur chef, Instant le) {
        exiger(etat == EtatDemandeTraiteur.SOUMISE);
        passer(EtatDemandeTraiteur.PRECISION_DEMANDEE, chef, le, Optional.of(precision));
    }

    /**
     * Le chef déclare servie la demande acceptée : sa proposition sort de l'inventaire du site.
     *
     * @return l'événement à publier pour l'inventaire
     */
    public DemandeTraiteurServie servir(Acteur chef, Instant le) {
        exiger(etat == EtatDemandeTraiteur.ACCEPTEE);
        passer(EtatDemandeTraiteur.SERVIE, chef, le, Optional.empty());
        List<ArticlePropose> articles = acceptation.orElseThrow().proposition().articles();
        return new DemandeTraiteurServie(identite.locataire(), identite.id().valeur(), identite.site().valeur(),
                IntStream.range(0, articles.size()).mapToObj(rang -> servi(rang, articles.get(rang))).toList(),
                new DemandeTraiteurServie.Service(chef.sujet(), le));
    }

    /**
     * Le résident donne, remplace ou retire (vide) l'adresse où il est avisé, tant que la demande n'est pas finale ; le consentement
     * et le canal du tenant sont vérifiés à la saisie ({@link CourrielAvis#consentie}).
     */
    public void definirAvis(Optional<CourrielAvis> nouvel) {
        exiger(!etat.estFinale());
        avis = Objects.requireNonNull(nouvel, "nouvel");
    }

    /** La demande a-t-elle été déposée par cette personne ? */
    public boolean estDemandeePar(Acteur personne) {
        return identite.demandeur().equals(personne);
    }

    /** Dernier message du chef au résident (motif d'un refus, précision demandée, mot d'acceptation) ; vide après une modification. */
    public Optional<TexteBorne> message() {
        return etapes.getLast().message();
    }

    private static DemandeTraiteurServie.ArticleServi servi(int rang, ArticlePropose article) {
        return new DemandeTraiteurServie.ArticleServi(rang, article.nature().name(), article.objetId(), article.quantite(),
                article.uniteId());
    }

    private static void exiger(boolean admise) {
        if (!admise) {
            throw new TransitionInvalide();
        }
    }

    private void passer(EtatDemandeTraiteur cible, Acteur par, Instant le, Optional<TexteBorne> message) {
        if (etapes.size() >= ETAPES_MAX) {
            throw new JournalDemandeComplet();
        }
        etapes.add(new Etape(cible, par, le, message));
        etat = cible;
        if (cible.estAvisee() && !estDemandeePar(par)) {
            changements.add(new EtatDemandeTraiteurChange(identite.locataire(), identite.id().valeur(), cible.name(),
                    avis.map(CourrielAvis::valeur)));
        }
        if (cible.estFinale()) {
            avis = Optional.empty();
        }
    }

    public Identite identite() {
        return identite;
    }

    public Besoin besoin() {
        return besoin;
    }

    public EtatDemandeTraiteur etat() {
        return etat;
    }

    public Optional<Acceptation> acceptation() {
        return acceptation;
    }

    /** Adresse d'avis consentie ; vide si le résident n'en a pas donné ou si la demande est finale. */
    public Optional<CourrielAvis> avis() {
        return avis;
    }

    /** Changements d'état faits par une autre personne que le demandeur depuis le chargement, à publier après l'écriture. */
    public List<EtatDemandeTraiteurChange> changements() {
        return List.copyOf(changements);
    }

    /** Journal complet, dans l'ordre. */
    public List<Etape> etapes() {
        return List.copyOf(etapes);
    }

    /** Étapes ajoutées depuis le chargement, avec leur rang (à partir de 0) dans le journal. */
    public List<Etape> etapesNouvelles() {
        return List.copyOf(etapes.subList(etapesChargees, etapes.size()));
    }

    /** Rang, dans le journal, de la première étape nouvelle. */
    public int rangPremiereNouvelle() {
        return etapesChargees;
    }

    /** Version telle que chargée (0 pour une demande neuve) : l'écriture est conditionnelle sur elle. */
    public VersionAgregat versionChargee() {
        return versionChargee;
    }

    /** Version après l'écriture : une de plus par écriture, quel que soit le nombre d'étapes ajoutées. */
    public VersionAgregat versionSuivante() {
        return estNeuve() ? VersionAgregat.INITIALE : versionChargee.suivante();
    }
}
