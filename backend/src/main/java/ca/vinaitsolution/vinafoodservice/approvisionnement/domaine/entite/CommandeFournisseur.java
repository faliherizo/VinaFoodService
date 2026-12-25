package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.AvenantsTropNombreux;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonModifiable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeSansLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeVide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.EnvoiNonEnEchec;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LignesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionCommencee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Annulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ChangementAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Confirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CycleCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EchecsEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAnnulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OrigineConfirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Commande d'un site à un fournisseur (EF-36, EF-37 ; ADR 0122) : préparée par le chef depuis les besoins calculés, ses quantités
 * ajustées tant qu'elle est en brouillon, soumise, puis validée et envoyée — ou retournée avec un commentaire — par une autre
 * personne que celle qui l'a soumise. Un bon envoyé ne change plus que par un avenant tracé ; il se confirme, s'annule avant sa
 * réception, et l'échec de son envoi se consigne par canal puis se renvoie (VF-92, ADR 0206). Chaque changement succède à la version
 * lue (ADR 0040).
 */
public final class CommandeFournisseur {

    public static final int LIGNES_MAX = 500;
    public static final String CHAMP_LIGNES = "lignes";
    public static final String AVENANT_LIGNE_INCONNUE = "approvisionnement.avenant.ligne-inconnue";
    public static final String AVENANT_SANS_CHANGEMENT = "approvisionnement.avenant.sans-changement";

    private final CommandeId id;
    private final LocataireId locataire;
    private final Entete entete;
    private final Acte preparation;
    private Suivi suivi;
    private CycleCommandeFournisseur cycle;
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

    /** Préparation (qui, quand), suivi, ce qui suit l'envoi et lignes : l'état d'une commande enregistrée. */
    public record Contenu(Acte preparation, Suivi suivi, CycleCommandeFournisseur cycle, List<LigneCommandeFournisseur> lignes) {

        public Contenu {
            Objects.requireNonNull(preparation, "preparation");
            Objects.requireNonNull(suivi, "suivi");
            Objects.requireNonNull(cycle, "cycle");
            lignes = List.copyOf(lignes);
        }

        /** Commande sans avenant, confirmation, annulation ni échec d'envoi. */
        public Contenu(Acte preparation, Suivi suivi, List<LigneCommandeFournisseur> lignes) {
            this(preparation, suivi, CycleCommandeFournisseur.INITIAL, lignes);
        }
    }

    public CommandeFournisseur(CommandeId id, LocataireId locataire, Entete entete, Contenu contenu) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.entete = Objects.requireNonNull(entete, "entete");
        this.preparation = contenu.preparation();
        this.suivi = contenu.suivi();
        this.cycle = contenu.cycle();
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

    /**
     * Envoyée → confirmée (VF-92) : origine {@code INTERNE} (accord reçu hors plateforme) ou {@code FOURNISSEUR} (espace fournisseur,
     * VF-93). Le fournisseur a le bon : l'échec d'envoi éventuel est levé.
     */
    public void confirmer(OrigineConfirmation origine, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() != EtatCommandeFournisseur.ENVOYEE) {
            throw new TransitionInvalide();
        }
        suivi = new Suivi(EtatCommandeFournisseur.CONFIRMEE, suivante, suivi.validation(), suivi.envoyeeLe());
        cycle = cycle.confirme(new Confirmation(origine, new Acte(modification.auteur(), modification.le())));
    }

    /**
     * Annule la commande avec un motif (VF-92), avant toute réception.
     *
     * @return vrai si son bon avait été émis (l'engagement tombe, le fournisseur est avisé)
     * @throws TransitionInvalide  si elle est déjà annulée
     * @throws ReceptionCommencee si une réception est commencée
     */
    public boolean annuler(MotifAnnulation motif, Modification modification, boolean receptionCommencee) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!suivi.etat().estAnnulable()) {
            throw new TransitionInvalide();
        }
        if (receptionCommencee) {
            throw new ReceptionCommencee();
        }
        boolean etaitEmise = suivi.etat().estEnvoyee();
        suivi = new Suivi(EtatCommandeFournisseur.ANNULEE, suivante, suivi.validation(), suivi.envoyeeLe());
        cycle = cycle.annule(new Annulation(motif, new Acte(modification.auteur(), modification.le())));
        return etaitEmise;
    }

    /**
     * Avenant au bon envoyé ou confirmé (VF-92), avant toute réception : les quantités données remplacent celles des lignes ; la
     * commande revient à l'état envoyé (la nouvelle version est à confirmer) et son échec d'envoi est levé.
     *
     * @throws TransitionInvalide   si la commande n'est ni envoyée ni confirmée
     * @throws ReceptionCommencee  si une réception est commencée
     * @throws AvenantsTropNombreux au-delà de {@value Avenant#NUMERO_MAX} avenants
     * @throws ValidationEchouee    sur {@code lignes} : denrée absente de la commande, ou aucune quantité changée
     * @throws CommandeVide         si toutes les quantités deviendraient nulles
     */
    public Avenant amender(DemandeAvenant demande, Modification modification, boolean receptionCommencee) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!suivi.etat().estEnvoyee()) {
            throw new TransitionInvalide();
        }
        if (receptionCommencee) {
            throw new ReceptionCommencee();
        }
        if (cycle.avenant() >= Avenant.NUMERO_MAX) {
            throw new AvenantsTropNombreux();
        }
        List<LigneCommandeFournisseur> nouvelles = new ArrayList<>(lignes);
        List<ChangementAvenant> changements = changer(demande, nouvelles);
        if (nouvelles.stream().allMatch(ligne -> ligne.commandee().estNulle())) {
            throw new CommandeVide();
        }
        Avenant avenant = new Avenant(demande.id(), cycle.avenant() + 1, demande.motif(), new Acte(modification.auteur(), modification.le()),
                changements);
        lignes = List.copyOf(nouvelles);
        suivi = new Suivi(EtatCommandeFournisseur.ENVOYEE, suivante, suivi.validation(), suivi.envoyeeLe());
        cycle = cycle.amende(avenant.numero());
        return avenant;
    }

    /** Applique les quantités demandées à {@code nouvelles} ; rend les changements effectifs, triés par denrée. */
    private List<ChangementAvenant> changer(DemandeAvenant demande, List<LigneCommandeFournisseur> nouvelles) {
        List<ChangementAvenant> changements = new ArrayList<>();
        demande.quantites().forEach((denree, quantite) -> {
            int rang = rangDe(denree).orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP_LIGNES, AVENANT_LIGNE_INCONNUE));
            QuantiteCommandee avant = lignes.get(rang).commandee();
            if (avant.valeur().compareTo(quantite.valeur()) != 0) {
                changements.add(new ChangementAvenant(denree, avant, quantite));
                nouvelles.set(rang, lignes.get(rang).commander(quantite));
            }
        });
        if (changements.isEmpty()) {
            throw ValidationEchouee.surLeChamp(CHAMP_LIGNES, AVENANT_SANS_CHANGEMENT);
        }
        changements.sort(Comparator.comparing(changement -> changement.denree().valeur()));
        return changements;
    }

    /**
     * Consigne l'échec définitif de l'envoi par un canal (VF-92) : seulement sur une commande envoyée dont ce canal n'est pas déjà en
     * échec.
     *
     * @return vrai si la commande a changé (à enregistrer)
     */
    public boolean consignerEchec(CanalEnvoi canal, Modification modification) {
        if (suivi.etat() != EtatCommandeFournisseur.ENVOYEE || cycle.echecs().de(canal).isPresent()) {
            return false;
        }
        Revision suivante = suivi.revision().succeder(modification);
        suivi = new Suivi(suivi.etat(), suivante, suivi.validation(), suivi.envoyeeLe());
        cycle = cycle.avec(cycle.echecs().avec(canal, modification.le()));
        return true;
    }

    /**
     * Accusé de réception d'un envoi par ce canal (VF-92) : lève son échec.
     *
     * @return vrai si la commande a changé (à enregistrer)
     */
    public boolean accuser(CanalEnvoi canal, Modification modification) {
        if (cycle.echecs().de(canal).isEmpty()) {
            return false;
        }
        Revision suivante = suivi.revision().succeder(modification);
        suivi = new Suivi(suivi.etat(), suivante, suivi.validation(), suivi.envoyeeLe());
        cycle = cycle.avec(cycle.echecs().sans(canal));
        return true;
    }

    /**
     * Renvoie le bon en échec d'envoi (VF-92) : les échecs sont levés.
     *
     * @return les canaux à renvoyer (ceux qui étaient en échec)
     * @throws EnvoiNonEnEchec si aucun envoi n'est en échec
     */
    public Set<CanalEnvoi> renvoyer(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (cycle.echecs().estVide()) {
            throw new EnvoiNonEnEchec();
        }
        Set<CanalEnvoi> canaux = cycle.echecs().canaux();
        suivi = new Suivi(suivi.etat(), suivante, suivi.validation(), suivi.envoyeeLe());
        cycle = cycle.avec(EchecsEnvoi.AUCUN);
        return canaux;
    }

    private int rang(DenreeId denree) {
        return rangDe(denree).orElseThrow(LigneIntrouvable::new);
    }

    private OptionalInt rangDe(DenreeId denree) {
        return IntStream.range(0, lignes.size()).filter(rang -> lignes.get(rang).denree().equals(denree)).findFirst();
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

    public CycleCommandeFournisseur cycle() {
        return cycle;
    }

    public List<LigneCommandeFournisseur> lignes() {
        return lignes;
    }
}
