package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ApprobationParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SortieLigne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Transfert intersites (EF-54 ; ADR 0134) : un site envoie des denrées ou des mets à un autre site du tenant. Au-delà du seuil du
 * tenant, il attend l'approbation d'une autre personne ; approuvé ou sous le seuil, il est expédié (sortie de l'inventaire de
 * l'émetteur, valeur figée) et voyage ; le bénéficiaire confirme les quantités reçues, motive un écart, et la réception inscrit la
 * charge interne ; en transit, il peut être annulé et revenir à l'émetteur (VF-58). Chaque décision succède à la version lue (ADR 0040).
 */
public final class TransfertIntersite {

    public static final int LIGNES_MAX = 100;
    public static final String LIGNES_INVALIDES = "finance.transfert.lignes-invalides";
    public static final String QUANTITE_RECUE_INVALIDE = "finance.transfert.quantite-recue-invalide";
    public static final String MOTIF_REQUIS = "finance.transfert.motif-requis";

    private final TransfertId id;
    private final LocataireId locataire;
    private final Entete entete;
    private final Acte envoi;
    private Suivi suivi;
    private List<LigneTransfert> lignes;

    /** Numéro, nature, itinéraire et type de charge interne du tenant. */
    public record Entete(NumeroTransfert numero, NatureTransfert nature, Itineraire itineraire, TypeChargeInterneId typeCharge) {

        public Entete {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(itineraire, "itineraire");
            Objects.requireNonNull(typeCharge, "typeCharge");
        }
    }

    /** Décision sur un transfert à approuver : qui, quand, et le motif d'un refus. */
    public record Decision(Optional<Acte> acte, Optional<Motif> motifRefus) {

        public static final Decision AUCUNE = new Decision(Optional.empty(), Optional.empty());

        public Decision {
            Objects.requireNonNull(acte, "acte");
            Objects.requireNonNull(motifRefus, "motifRefus");
        }
    }

    /** Réception : qui, quand, et le motif d'un écart entre envoyé et reçu. */
    public record Reception(Acte acte, Optional<Motif> motifEcart) {

        public Reception {
            Objects.requireNonNull(acte, "acte");
            Objects.requireNonNull(motifEcart, "motifEcart");
        }
    }

    /** Annulation d'un transfert en transit (VF-58) : qui, quand, et son motif, exigé. */
    public record Annulation(Acte acte, Motif motif) {

        public Annulation {
            Objects.requireNonNull(acte, "acte");
            Objects.requireNonNull(motif, "motif");
        }
    }

    /** État, version courante, moment de l'expédition, décision, réception et annulation. */
    public record Suivi(EtatTransfert etat, Revision revision, Optional<Instant> expedieLe, Decision decision,
                        Optional<Reception> reception, Optional<Annulation> annulation) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(expedieLe, "expedieLe");
            Objects.requireNonNull(decision, "decision");
            Objects.requireNonNull(reception, "reception");
            Objects.requireNonNull(annulation, "annulation");
        }
    }

    /** Envoi (qui, quand), suivi et lignes : l'état d'un transfert enregistré. */
    public record Contenu(Acte envoi, Suivi suivi, List<LigneTransfert> lignes) {

        public Contenu {
            Objects.requireNonNull(envoi, "envoi");
            Objects.requireNonNull(suivi, "suivi");
            lignes = List.copyOf(lignes);
        }
    }

    /** Qui envoie, quand, les lignes valorisées à l'estimation et le seuil d'approbation du tenant. */
    public record Envoi(Acte par, List<LigneTransfert> lignes, SeuilApprobation seuil) {

        public Envoi {
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(seuil, "seuil");
            lignes = List.copyOf(lignes);
        }
    }

    /** Quantités reçues, dans l'ordre des lignes, et motif d'un écart. */
    public record ReceptionSaisie(List<Quantite> recues, Optional<Motif> motif) {

        public ReceptionSaisie {
            recues = List.copyOf(recues);
            Objects.requireNonNull(motif, "motif");
        }
    }

    public TransfertIntersite(TransfertId id, LocataireId locataire, Entete entete, Contenu contenu) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.entete = Objects.requireNonNull(entete, "entete");
        this.envoi = contenu.envoi();
        this.suivi = contenu.suivi();
        this.lignes = contenu.lignes();
    }

    /**
     * Nouveau transfert, en version 0 : à approuver si sa valeur estimée dépasse le seuil, sinon en transit (à expédier aussitôt).
     *
     * @throws ValidationEchouee sur {@code lignes} sans ligne ou au-delà de {@value #LIGNES_MAX}
     */
    public static TransfertIntersite envoyer(TransfertId id, LocataireId locataire, Entete entete, Envoi envoi) {
        if (envoi.lignes().isEmpty() || envoi.lignes().size() > LIGNES_MAX) {
            throw ValidationEchouee.surLeChamp("lignes", LIGNES_INVALIDES);
        }
        EtatTransfert etat = envoi.seuil().estDepassePar(somme(envoi.lignes(), ligne -> ligne.valorisation().valeur()))
                ? EtatTransfert.A_APPROUVER : EtatTransfert.EN_TRANSIT;
        Suivi suivi = new Suivi(etat, Revision.initiale(envoi.par().par(), envoi.par().le()), Optional.empty(), Decision.AUCUNE,
                Optional.empty(), Optional.empty());
        return new TransfertIntersite(id, locataire, entete, new Contenu(envoi.par(), suivi, envoi.lignes()));
    }

    /** Doit-il être expédié (en transit, pas encore sorti de l'inventaire de l'émetteur) ? */
    public boolean estAExpedier() {
        return suivi.etat() == EtatTransfert.EN_TRANSIT && suivi.expedieLe().isEmpty();
    }

    /**
     * Fige la valeur de chaque ligne, dans l'ordre, et les lots réellement sortis, au moment où la marchandise quitte l'émetteur.
     *
     * @throws TransitionInvalide si le transfert n'est pas à expédier
     */
    public void expedier(List<SortieLigne> sorties, Instant le) {
        if (!estAExpedier()) {
            throw new TransitionInvalide();
        }
        if (sorties.size() != lignes.size()) {
            throw new IllegalArgumentException("une sortie par ligne est attendue");
        }
        List<LigneTransfert> valorisees = new ArrayList<>();
        for (int rang = 0; rang < lignes.size(); rang++) {
            valorisees.add(lignes.get(rang).expedier(sorties.get(rang)));
        }
        lignes = List.copyOf(valorisees);
        suivi = new Suivi(suivi.etat(), suivi.revision(), Optional.of(le), suivi.decision(), suivi.reception(), Optional.empty());
    }

    /** À approuver → en transit (à expédier), par une autre personne que celle qui l'a envoyé. */
    public void approuver(Modification modification) {
        Revision suivante = exigerDecision(modification);
        suivi = new Suivi(EtatTransfert.EN_TRANSIT, suivante, Optional.empty(),
                new Decision(Optional.of(new Acte(modification.auteur(), modification.le())), Optional.empty()), Optional.empty(),
                Optional.empty());
    }

    /** À approuver → refusé, avec son motif : rien ne sort de l'inventaire. */
    public void refuser(Motif motif, Modification modification) {
        Revision suivante = exigerDecision(modification);
        suivi = new Suivi(EtatTransfert.REFUSE, suivante, Optional.empty(),
                new Decision(Optional.of(new Acte(modification.auteur(), modification.le())), Optional.of(motif)), Optional.empty(),
                Optional.empty());
    }

    private Revision exigerDecision(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() != EtatTransfert.A_APPROUVER) {
            throw new TransitionInvalide();
        }
        if (envoi.par().equals(modification.auteur())) {
            throw new ApprobationParLAuteur();
        }
        return suivante;
    }

    /**
     * En transit et expédié → reçu : les quantités reçues (au plus l'envoyé), un motif dès qu'une ligne diffère ; la charge interne
     * vaut ce qui a été reçu, au coût de l'expédition.
     *
     * @throws TransitionInvalide si le transfert n'est pas en transit
     * @throws ValidationEchouee  sur {@code lignes[i].quantiteRecue} ou sur {@code motif}
     */
    public ChargeInterne recevoir(ReceptionSaisie saisie, Modification modification, ChargeInterneId charge) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!estEnTransit()) {
            throw new TransitionInvalide();
        }
        lignes = recues(saisie);
        Acte acte = new Acte(modification.auteur(), modification.le());
        suivi = new Suivi(EtatTransfert.RECU, suivante, suivi.expedieLe(), suivi.decision(),
                Optional.of(new Reception(acte, saisie.motif())), Optional.empty());
        Itineraire itineraire = entete.itineraire();
        return new ChargeInterne(charge, locataire, id, new ChargeInterne.Imputation(itineraire.beneficiaire(), itineraire.emetteur(),
                entete.typeCharge()), valeurRecue(), acte);
    }

    private List<LigneTransfert> recues(ReceptionSaisie saisie) {
        if (saisie.recues().size() != lignes.size()) {
            throw ValidationEchouee.surLeChamp("lignes", QUANTITE_RECUE_INVALIDE);
        }
        List<ErreurChamp> erreurs = new ArrayList<>();
        List<LigneTransfert> recues = new ArrayList<>();
        for (int rang = 0; rang < lignes.size(); rang++) {
            BigDecimal recue = saisie.recues().get(rang).valeur();
            if (!Quantite.estValide(recue, true) || recue.compareTo(lignes.get(rang).quantite().valeur()) > 0) {
                erreurs.add(new ErreurChamp("lignes[" + rang + "].quantiteRecue", QUANTITE_RECUE_INVALIDE));
            }
            recues.add(lignes.get(rang).recevoir(saisie.recues().get(rang)));
        }
        if (saisie.motif().isEmpty() && recues.stream().anyMatch(ligne -> ligne.ecart().signum() != 0)) {
            erreurs.add(new ErreurChamp("motif", MOTIF_REQUIS));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return List.copyOf(recues);
    }

    /**
     * En transit et expédié → annulé (VF-58, ADR 0185) : le transfert revient à l'inventaire de l'émetteur, sans charge interne. Le site
     * émetteur l'annule, ou le site bénéficiaire le refuse à l'arrivée ; un transfert reçu ne s'annule plus.
     *
     * @throws TransitionInvalide si le transfert n'est pas en transit
     */
    public void annuler(Motif motif, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!estEnTransit()) {
            throw new TransitionInvalide();
        }
        suivi = new Suivi(EtatTransfert.ANNULE, suivante, suivi.expedieLe(), suivi.decision(), Optional.empty(),
                Optional.of(new Annulation(new Acte(modification.auteur(), modification.le()), motif)));
    }

    private boolean estEnTransit() {
        return suivi.etat() == EtatTransfert.EN_TRANSIT && suivi.expedieLe().isPresent();
    }

    /** Valeur envoyée : somme des lignes, au cent. */
    public BigDecimal valeur() {
        return somme(lignes, ligne -> ligne.valorisation().valeur());
    }

    /** Valeur reçue : somme des quantités reçues au coût de l'expédition, au cent ; zéro avant la réception. */
    public BigDecimal valeurRecue() {
        return somme(lignes, LigneTransfert::valeurRecue);
    }

    private static BigDecimal somme(List<LigneTransfert> lignes, Function<LigneTransfert, BigDecimal> montant) {
        return lignes.stream().map(montant).reduce(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT), BigDecimal::add);
    }

    public TransfertId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Entete entete() {
        return entete;
    }

    public Acte envoi() {
        return envoi;
    }

    public Suivi suivi() {
        return suivi;
    }

    public EtatTransfert etat() {
        return suivi.etat();
    }

    public Revision revision() {
        return suivi.revision();
    }

    public List<LigneTransfert> lignes() {
        return lignes;
    }
}
