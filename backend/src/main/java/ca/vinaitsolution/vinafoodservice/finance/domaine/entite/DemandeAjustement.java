package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.EmissionParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionDemandeInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DecisionFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Demande de crédit ou de charge adressée à un fournisseur à partir des écarts d'une facture (EF-43 ; ADR 0147). Préparée en
 * brouillon (lignes et facteurs figés, nature déduite du signe des écarts, numéro séquentiel par tenant), émise — par une autre
 * personne que celle qui l'a préparée au-delà du seuil de double contrôle —, acceptée (en entier ou en partie) ou refusée avec motif
 * par le fournisseur, puis réglée. Chaque transition succède à la version lue (ADR 0040) ; une transition que l'état ne permet pas
 * est refusée.
 */
public final class DemandeAjustement {

    public static final String LIGNES_INVALIDES = "finance.demande.lignes-invalides";
    public static final String NATURES_MELANGEES = "finance.demande.natures-melangees";
    public static final String MONTANT_ACCEPTE_INVALIDE = "finance.demande.montant-accepte-invalide";

    private final DemandeId id;
    private final LocataireId locataire;
    private final Entete entete;
    private final Contenu contenu;
    private Suivi suivi;

    /** Identifiant de la demande et tenant auquel elle appartient. */
    public record Identite(DemandeId id, LocataireId locataire) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
        }
    }

    /** Numéro (porteur de la nature), facture d'origine, fournisseur, site et devise. */
    public record Entete(NumeroAjustement numero, NatureAjustement nature, Origine origine, Devise devise) {

        public Entete {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(devise, "devise");
        }
    }

    /** Facture dont les écarts fondent la demande, son fournisseur et son site. */
    public record Origine(FactureId facture, FournisseurId fournisseur, SiteId site) {

        public Origine {
            Objects.requireNonNull(facture, "facture");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(site, "site");
        }
    }

    /** Lignes et motif figés à la préparation, et qui l'a préparée. */
    public record Contenu(List<LigneAjustement> lignes, Justification motif, Acte preparation) {

        public Contenu {
            lignes = List.copyOf(lignes);
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(preparation, "preparation");
        }
    }

    /** État, version courante, émission, réponse du fournisseur et règlement. */
    public record Suivi(EtatAjustement etat, Revision revision, Optional<Acte> emission, Optional<ReponseFournisseur> reponse,
                        Optional<Acte> reglement) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(emission, "emission");
            Objects.requireNonNull(reponse, "reponse");
            Objects.requireNonNull(reglement, "reglement");
        }
    }

    /** Facture d'origine, devise, lignes et motif d'une demande à préparer, et qui la prépare. */
    public record Preparation(Origine origine, Devise devise, List<LigneAjustement> lignes, Justification motif, Acte par) {

        public Preparation {
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(devise, "devise");
            lignes = List.copyOf(lignes);
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(par, "par");
        }
    }

    public DemandeAjustement(Identite identite, Entete entete, Contenu contenu, Suivi suivi) {
        Objects.requireNonNull(identite, "identite");
        this.id = identite.id();
        this.locataire = identite.locataire();
        this.entete = Objects.requireNonNull(entete, "entete");
        this.contenu = Objects.requireNonNull(contenu, "contenu");
        this.suivi = Objects.requireNonNull(suivi, "suivi");
    }

    /**
     * Nature d'une demande qui porterait ces lignes : crédit si leurs écarts sont positifs, charge s'ils sont négatifs.
     *
     * @throws ValidationEchouee sur {@code denreeIds} sans ligne, avec un écart nul, ou avec des écarts de signes opposés
     */
    public static NatureAjustement natureDe(List<LigneAjustement> lignes) {
        if (lignes.isEmpty() || lignes.stream().anyMatch(ligne -> ligne.ecart().signum() == 0)) {
            throw ValidationEchouee.surLeChamp("denreeIds", LIGNES_INVALIDES);
        }
        Set<NatureAjustement> natures = lignes.stream().map(ligne -> NatureAjustement.de(ligne.ecart()).orElseThrow())
                .collect(Collectors.toSet());
        if (natures.size() > 1) {
            throw ValidationEchouee.surLeChamp("denreeIds", NATURES_MELANGEES);
        }
        return natures.iterator().next();
    }

    /**
     * Nouvelle demande en brouillon, version 0 ; le numéro est tiré pour sa nature.
     *
     * @throws ValidationEchouee voir {@link #natureDe(List)}
     */
    public static DemandeAjustement preparer(DemandeId id, LocataireId locataire, Preparation preparation,
                                             Function<NatureAjustement, NumeroAjustement> numerotation) {
        Acte par = preparation.par();
        NatureAjustement nature = natureDe(preparation.lignes());
        Entete entete = new Entete(numerotation.apply(nature), nature, preparation.origine(), preparation.devise());
        Suivi suivi = new Suivi(EtatAjustement.BROUILLON, Revision.initiale(par.par(), par.le()), Optional.empty(), Optional.empty(),
                Optional.empty());
        return new DemandeAjustement(new Identite(id, locataire), entete, new Contenu(preparation.lignes(), preparation.motif(), par), suivi);
    }

    /**
     * Brouillon → émise ; au-delà du seuil de double contrôle, par une autre personne que celle qui l'a préparée. Rend l'événement à
     * publier dans la même transaction.
     *
     * @throws TransitionDemandeInvalide si la demande n'est pas un brouillon
     * @throws EmissionParLAuteur        si le seuil est dépassé et que l'auteur de la préparation l'émet
     */
    public EvenementDomaine emettre(Modification modification, SeuilDoubleControle seuil) {
        Revision suivante = exigerEtat(EtatAjustement.BROUILLON, modification);
        if (seuil.estDepassePar(montant()) && contenu.preparation().par().equals(modification.auteur())) {
            throw new EmissionParLAuteur();
        }
        Acte emission = new Acte(modification.auteur(), modification.le());
        suivi = new Suivi(EtatAjustement.EMISE, suivante, Optional.of(emission), Optional.empty(), Optional.empty());
        return evenementEmission(emission);
    }

    private EvenementDomaine evenementEmission(Acte emission) {
        Origine origine = entete.origine();
        DemandeCreditEmise.Destinataire destinataire = new DemandeCreditEmise.Destinataire(origine.fournisseur().valeur(),
                origine.site().valeur());
        DemandeCreditEmise.Somme somme = new DemandeCreditEmise.Somme(montant(), entete.devise().code());
        if (entete.nature() == NatureAjustement.CREDIT) {
            return new DemandeCreditEmise(locataire, id.valeur(), entete.numero().valeur(), destinataire, somme, emission.le());
        }
        return new DemandeChargeEmise(locataire, id.valeur(), entete.numero().valeur(), destinataire, somme, emission.le());
    }

    /**
     * Émise → acceptée, en entier ou en partie, ou refusée avec le motif du fournisseur, par le canal que le serveur a déterminé
     * (ADR 0174). Rend l'événement à publier dans la même transaction, avec l'écart à contrepasser (ADR 0209).
     *
     * @throws TransitionDemandeInvalide si la demande n'est pas émise
     * @throws ValidationEchouee         sur {@code motif} pour un refus sans motif ; sur {@code montantAccepte} pour un montant accepté
     *                                   joint à un refus, non positif, supérieur au montant demandé ou au-delà du cent
     */
    public EvenementDomaine consignerReponse(DecisionFournisseur decision, CanalRepondant canal, Modification modification) {
        Revision suivante = exigerEtat(EtatAjustement.EMISE, modification);
        boolean estAcceptee = decision.estAcceptee();
        if (!estAcceptee && decision.motifRefus().isEmpty()) {
            throw ValidationEchouee.surLeChamp("motif", Justification.INVALIDE);
        }
        Optional<BigDecimal> partiel = montantAcceptePartiel(decision);
        Acte acte = new Acte(modification.auteur(), modification.le());
        ReponseFournisseur reponse = new ReponseFournisseur(acte, estAcceptee, estAcceptee ? Optional.empty() : decision.motifRefus(), canal,
                partiel);
        suivi = new Suivi(estAcceptee ? EtatAjustement.ACCEPTEE : EtatAjustement.REFUSEE, suivante, suivi.emission(), Optional.of(reponse),
                Optional.empty());
        ReponseFournisseurDonnee.Ecart ecart = new ReponseFournisseurDonnee.Ecart(entete.origine().site().valeur(),
                entete.nature() == NatureAjustement.CREDIT, montantContrepasse(), entete.devise().code(), suivi.emission().orElseThrow().le());
        return new ReponseFournisseurDonnee(locataire, id.valeur(), entete.numero().valeur(), canal.name(), acte.le(), ecart);
    }

    /** Montant accepté d'une acceptation partielle, au cent ; aucun pour une acceptation totale (montant égal) ou sans montant. */
    private Optional<BigDecimal> montantAcceptePartiel(DecisionFournisseur decision) {
        if (decision.montantAccepte().isEmpty()) {
            return Optional.empty();
        }
        BigDecimal accepte = decision.montantAccepte().orElseThrow();
        BigDecimal demande = montant();
        boolean estValide = decision.estAcceptee() && accepte.signum() > 0 && accepte.compareTo(demande) <= 0
                && accepte.stripTrailingZeros().scale() <= Valorisation.DECIMALES_MONTANT;
        if (!estValide) {
            throw ValidationEchouee.surLeChamp("montantAccepte", MONTANT_ACCEPTE_INVALIDE);
        }
        return accepte.compareTo(demande) == 0 ? Optional.empty() : Optional.of(accepte.setScale(Valorisation.DECIMALES_MONTANT));
    }

    /**
     * Part de l'imputation d'émission à contrepasser (ADR 0209), positive : le montant demandé si la demande est refusée, l'écart entre
     * le montant demandé et le montant accepté pour une acceptation partielle, zéro sinon (acceptation totale, ou aucune réponse).
     */
    public BigDecimal montantContrepasse() {
        BigDecimal zero = BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT);
        return suivi.reponse().map(reponse -> reponse.estAcceptee() ? reponse.montantAccepte().map(montant()::subtract).orElse(zero)
                : montant()).orElse(zero);
    }

    /** Acceptée → réglée : le crédit ou la charge est porté au compte du fournisseur. */
    public void regler(Modification modification) {
        Revision suivante = exigerEtat(EtatAjustement.ACCEPTEE, modification);
        suivi = new Suivi(EtatAjustement.REGLEE, suivante, suivi.emission(), suivi.reponse(),
                Optional.of(new Acte(modification.auteur(), modification.le())));
    }

    private Revision exigerEtat(EtatAjustement attendu, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() != attendu) {
            throw new TransitionDemandeInvalide();
        }
        return suivante;
    }

    /** Montant demandé : somme des valeurs absolues des écarts, au cent. */
    public BigDecimal montant() {
        return contenu.lignes().stream().map(LigneAjustement::montant)
                .reduce(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT), BigDecimal::add);
    }

    /** Une demande refusée libère ses lignes ; toute autre les retient. */
    public boolean estEnCours() {
        return suivi.etat() != EtatAjustement.REFUSEE;
    }

    public DemandeId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Entete entete() {
        return entete;
    }

    public Contenu contenu() {
        return contenu;
    }

    public Suivi suivi() {
        return suivi;
    }

    public EtatAjustement etat() {
        return suivi.etat();
    }

    public Revision revision() {
        return suivi.revision();
    }
}
