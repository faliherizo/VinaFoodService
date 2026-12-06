package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonModifiable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeSansLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeVide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LignesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Commande d'un site à un fournisseur (EF-36, EF-37 ; ADR 0122) : préparée par le chef depuis les besoins calculés, ses quantités
 * ajustées tant qu'elle est en brouillon, soumise, puis validée et envoyée — ou retournée avec un commentaire — par une autre
 * personne que celle qui l'a soumise. Un bon envoyé est figé. Chaque changement succède à la version lue (ADR 0040).
 */
public final class CommandeFournisseur {

    public static final int LIGNES_MAX = 500;

    private final CommandeId id;
    private final LocataireId locataire;
    private final Entete entete;
    private final Acte preparation;
    private Suivi suivi;
    private List<LigneCommandeFournisseur> lignes;

    /** Numéro, site, fournisseur, jours de menus couverts et livraison prévue. */
    public record Entete(NumeroCommandeFournisseur numero, SiteId site, FournisseurId fournisseur, Livraison livraison) {

        public Entete {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(livraison, "livraison");
        }
    }

    /** Jours de menus couverts et jour de livraison prévu. */
    public record Livraison(PeriodeBesoins periode, LocalDate prevueLe) {

        public Livraison {
            Objects.requireNonNull(periode, "periode");
            Objects.requireNonNull(prevueLe, "prevueLe");
        }
    }

    /** État, version courante, validation et moment de l'envoi. */
    public record Suivi(EtatCommandeFournisseur etat, Revision revision, Validation validation, Optional<Instant> envoyeeLe) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(validation, "validation");
            Objects.requireNonNull(envoyeeLe, "envoyeeLe");
        }
    }

    /** Préparation (qui, quand), suivi et lignes : l'état d'une commande enregistrée. */
    public record Contenu(Acte preparation, Suivi suivi, List<LigneCommandeFournisseur> lignes) {

        public Contenu {
            Objects.requireNonNull(preparation, "preparation");
            Objects.requireNonNull(suivi, "suivi");
            lignes = List.copyOf(lignes);
        }
    }

    public CommandeFournisseur(CommandeId id, LocataireId locataire, Entete entete, Contenu contenu) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.entete = Objects.requireNonNull(entete, "entete");
        this.preparation = contenu.preparation();
        this.suivi = contenu.suivi();
        this.lignes = contenu.lignes();
    }

    /** Qui prépare, quand, et les lignes proposées. */
    public record Preparation(Acte par, List<LigneCommandeFournisseur> lignes) {

        public Preparation {
            Objects.requireNonNull(par, "par");
            lignes = List.copyOf(lignes);
        }
    }

    /**
     * Brouillon de commande, en version 0.
     *
     * @throws CommandeSansLigne    sans aucune ligne
     * @throws LignesTropNombreuses au-delà de {@value #LIGNES_MAX} lignes
     */
    public static CommandeFournisseur preparer(CommandeId id, LocataireId locataire, Entete entete, Preparation preparation) {
        exigerLignes(preparation.lignes());
        Acte par = preparation.par();
        Suivi initial = new Suivi(EtatCommandeFournisseur.BROUILLON, Revision.initiale(par.par(), par.le()), Validation.AUCUNE, Optional.empty());
        return new CommandeFournisseur(id, locataire, entete, new Contenu(par, initial, preparation.lignes()));
    }

    /**
     * @throws CommandeSansLigne    sans aucune ligne
     * @throws LignesTropNombreuses au-delà de {@value #LIGNES_MAX} lignes
     */
    public static void exigerLignes(List<LigneCommandeFournisseur> lignes) {
        if (lignes.isEmpty()) {
            throw new CommandeSansLigne();
        }
        if (lignes.size() > LIGNES_MAX) {
            throw new LignesTropNombreuses();
        }
    }

    /** Remplace la quantité commandée d'une denrée ; la proposition reste à côté. */
    public void commander(DenreeId denree, QuantiteCommandee quantite, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!suivi.etat().estModifiable()) {
            throw new CommandeNonModifiable();
        }
        List<LigneCommandeFournisseur> nouvelles = new ArrayList<>(lignes);
        int rang = rang(denree);
        nouvelles.set(rang, lignes.get(rang).commander(quantite));
        lignes = List.copyOf(nouvelles);
        suivi = new Suivi(suivi.etat(), suivante, suivi.validation(), suivi.envoyeeLe());
    }

    /** Brouillon → à valider ; refusée si rien n'est commandé. */
    public void soumettre(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() != EtatCommandeFournisseur.BROUILLON) {
            throw new TransitionInvalide();
        }
        if (lignes.stream().allMatch(ligne -> ligne.commandee().estNulle())) {
            throw new CommandeVide();
        }
        suivi = new Suivi(EtatCommandeFournisseur.A_VALIDER, suivante, Validation.soumise(modification.auteur(), modification.le()), Optional.empty());
    }

    /** À valider → envoyée, par une autre personne que celle qui l'a soumise ; le bon est désormais figé. */
    public void valider(Modification modification) {
        Revision suivante = exigerDecision(modification);
        suivi = new Suivi(EtatCommandeFournisseur.ENVOYEE, suivante,
                suivi.validation().decidee(modification.auteur(), modification.le(), Optional.empty()), Optional.of(modification.le()));
    }

    /** À valider → brouillon, avec le commentaire de la personne qui la retourne au chef. */
    public void retourner(Commentaire commentaire, Modification modification) {
        Revision suivante = exigerDecision(modification);
        suivi = new Suivi(EtatCommandeFournisseur.BROUILLON, suivante,
                suivi.validation().decidee(modification.auteur(), modification.le(), Optional.of(commentaire)), Optional.empty());
    }

    private Revision exigerDecision(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() != EtatCommandeFournisseur.A_VALIDER) {
            throw new TransitionInvalide();
        }
        if (suivi.validation().estSoumisePar(modification.auteur())) {
            throw new ValidationParLAuteur();
        }
        return suivante;
    }

    private int rang(DenreeId denree) {
        for (int rang = 0; rang < lignes.size(); rang++) {
            if (lignes.get(rang).denree().equals(denree)) {
                return rang;
            }
        }
        throw new LigneIntrouvable();
    }

    /** Somme des montants des lignes, au cent. */
    public BigDecimal montant() {
        return lignes.stream().map(LigneCommandeFournisseur::montant).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    public CommandeId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Entete entete() {
        return entete;
    }

    public Acte preparation() {
        return preparation;
    }

    public Suivi suivi() {
        return suivi;
    }

    public EtatCommandeFournisseur etat() {
        return suivi.etat();
    }

    public Revision revision() {
        return suivi.revision();
    }

    public List<LigneCommandeFournisseur> lignes() {
        return lignes;
    }
}
