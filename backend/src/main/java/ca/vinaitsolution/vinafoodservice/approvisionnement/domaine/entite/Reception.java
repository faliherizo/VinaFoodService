package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ArticlesAConstater;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.AucunReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonEnvoyee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PhotoSansNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PlafondPhotos;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionAttesteeFigee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionDejaCommencee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SansReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SubstitutDejaAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EntreeRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroDemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Reliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Réception d'une commande envoyée (EF-39 à EF-42 ; ADR 0130) : le chef constate au quai chaque article commandé — quantité livrée,
 * non-conformité et retour, substitution, péremption —, reprend la saisie au besoin (chaque constat s'ajoute, le dernier fait foi),
 * puis atteste la réception : elle se fige, ce qui est gardé entre en inventaire et les retours deviennent une demande de
 * remboursement. Chaque écriture succède à la version lue (ADR 0040). Une réception reçoit une livraison (un bon) : attestée en gardant
 * le reliquat attendu, elle laisse une réception suivante, de rang suivant, recevoir les seules quantités restantes ; le reliquat se
 * solde aussi explicitement, avec un motif (VF-91, ADR 0203).
 */
public final class Reception {

    private final ReceptionId id;
    private final LocataireId locataire;
    private final Entete entete;
    private Suivi suivi;
    private final Map<DenreeId, ConstatSaisi> constats;
    private final List<ConstatSaisi> nouveaux = new ArrayList<>();
    private Optional<Attestation> nouvelleAttestation = Optional.empty();
    private Optional<SoldeReliquat> nouveauSolde = Optional.empty();

    /** Photos au plus par article et par réception (VF-91). */
    public static final int PHOTOS_MAXIMUM = 3;

    /** Commande reçue : identifiant, numéro, site et fournisseur. */
    public record Origine(CommandeId commande, NumeroCommandeFournisseur numero, SiteId site, FournisseurId fournisseur) {

        public Origine {
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseur, "fournisseur");
        }
    }

    /** Bon de livraison remis (numéro, jour de la livraison). */
    public record Bon(BonLivraison numero, LocalDate livreLe) {

        public Bon {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(livreLe, "livreLe");
        }
    }

    /**
     * Ce qui ne change plus après le commencement : origine, bon, articles attendus, commencement et rang de la livraison (1 pour la
     * première ; une réception suivante attend le reliquat de la précédente).
     */
    public record Entete(Origine origine, Bon bon, List<ArticleAttendu> articles, Acte commencee, int rang) {

        public Entete {
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(bon, "bon");
            articles = List.copyOf(articles);
            Objects.requireNonNull(commencee, "commencee");
            if (rang < 1) {
                throw new IllegalArgumentException("Rang de réception non positif");
            }
        }

        /** Première réception de la commande. */
        public Entete(Origine origine, Bon bon, List<ArticleAttendu> articles, Acte commencee) {
            this(origine, bon, articles, commencee, 1);
        }
    }

    /** État, version courante, attestation (qui, quand), derniers constats, reliquat et son solde (VF-91). */
    public record Suivi(EtatReception etat, Revision revision, Optional<Acte> attestee, List<ConstatSaisi> constats, Reliquat reliquat,
                        Optional<SoldeReliquat> solde) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(attestee, "attestee");
            constats = List.copyOf(constats);
            Objects.requireNonNull(reliquat, "reliquat");
            Objects.requireNonNull(solde, "solde");
            if (reliquat != Reliquat.AUCUN && etat != EtatReception.ATTESTEE || solde.isPresent() != (reliquat == Reliquat.SOLDE)) {
                throw new IllegalArgumentException("Reliquat incohérent avec l'état de la réception");
            }
        }

        /** Suivi sans reliquat. */
        public Suivi(EtatReception etat, Revision revision, Optional<Acte> attestee, List<ConstatSaisi> constats) {
            this(etat, revision, attestee, constats, Reliquat.AUCUN, Optional.empty());
        }
    }

    public Reception(ReceptionId id, LocataireId locataire, Entete entete, Suivi suivi) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.entete = Objects.requireNonNull(entete, "entete");
        this.suivi = Objects.requireNonNull(suivi, "suivi");
        this.constats = new LinkedHashMap<>();
        suivi.constats().forEach(constat -> constats.put(constat.denree(), constat));
    }

    /**
     * Réception en cours, en version 0 : les articles attendus sont les lignes commandées (quantité non nulle).
     *
     * @throws CommandeNonEnvoyee si la commande n'a pas été validée et envoyée
     */
    public static Reception commencer(ReceptionId id, CommandeFournisseur commande, Bon bon, Acte par) {
        if (commande.etat() != EtatCommandeFournisseur.ENVOYEE) {
            throw new CommandeNonEnvoyee();
        }
        CommandeFournisseur.Entete commandee = commande.entete();
        Origine origine = new Origine(commande.id(), commandee.numero(), commandee.site(), commandee.fournisseur());
        List<ArticleAttendu> articles = commande.lignes().stream().filter(ligne -> !ligne.commandee().estNulle())
                .map(ArticleAttendu::de).toList();
        return new Reception(id, commande.locataire(), new Entete(origine, bon, articles, par),
                new Suivi(EtatReception.EN_COURS, Revision.initiale(par.par(), par.le()), Optional.empty(), List.of()));
    }

    /**
     * Réception suivante d'une commande dont le reliquat est attendu (VF-91) : même origine, nouveau bon, rang suivant, en version 0 ;
     * elle n'attend que les articles restants, aux quantités restantes.
     *
     * @throws ReceptionDejaCommencee si la précédente est en cours, ou si la commande n'attend plus rien (reçue ou soldée)
     */
    public static Reception commencerSuivante(ReceptionId id, Reception precedente, Bon bon, Acte par) {
        if (precedente.etat() != EtatReception.ATTESTEE || precedente.reliquat() != Reliquat.ATTENDU) {
            throw new ReceptionDejaCommencee();
        }
        Entete entete = new Entete(precedente.entete.origine(), bon, precedente.articlesRestants(), par, precedente.entete.rang() + 1);
        return new Reception(id, precedente.locataire, entete,
                new Suivi(EtatReception.EN_COURS, Revision.initiale(par.par(), par.le()), Optional.empty(), List.of()));
    }

    /**
     * Constate un article : le constat s'ajoute et remplace le précédent de la même denrée.
     *
     * @throws ReceptionAttesteeFigee si la réception est attestée
     * @throws LigneIntrouvable       si la denrée n'est pas commandée
     * @throws SubstitutDejaAttendu   si le produit substitué est d'une autre denrée attendue ou déjà substituée à un autre article
     */
    public void constater(DenreeId denree, ConstatArticle constat, Modification modification) {
        Revision suivante = exigerEnCours(modification);
        article(denree);
        if (constat.substitution().flatMap(Substitution::produit).map(ProduitSubstitue::denree)
                .filter(substitut -> !substitut.equals(denree) && dejaAttendue(denree, substitut)).isPresent()) {
            throw new SubstitutDejaAttendu();
        }
        ConstatSaisi saisi = new ConstatSaisi(denree, constat, new Acte(modification.auteur(), modification.le()));
        constats.put(denree, saisi);
        nouveaux.add(saisi);
        suivi = new Suivi(suivi.etat(), suivante, suivi.attestee(), List.copyOf(constats.values()));
    }

    /** Atteste la réception en soldant la commande (VF-10) : rien ne reste attendu. */
    public Attestation attester(Modification modification) {
        return attester(modification, false);
    }

    /**
     * Atteste la réception : elle se fige ; rend ce qui entre en inventaire et la demande de remboursement des retours. Avec le reliquat
     * attendu (VF-91), les quantités restantes le restent, pour une réception suivante ; sinon, l'attestation solde la commande.
     *
     * @throws ReceptionAttesteeFigee si elle l'est déjà
     * @throws ArticlesAConstater     si un article commandé n'a pas été constaté
     * @throws SansReliquat           si le reliquat doit rester attendu alors que tout est livré
     */
    public Attestation attester(Modification modification, boolean reliquatAttendu) {
        Revision suivante = exigerEnCours(modification);
        if (entete.articles().stream().anyMatch(article -> !constats.containsKey(article.denree()))) {
            throw new ArticlesAConstater();
        }
        if (reliquatAttendu && articlesRestants().isEmpty()) {
            throw new SansReliquat();
        }
        Acte par = new Acte(modification.auteur(), modification.le());
        suivi = new Suivi(EtatReception.ATTESTEE, suivante, Optional.of(par), suivi.constats(),
                reliquatAttendu ? Reliquat.ATTENDU : Reliquat.AUCUN, Optional.empty());
        Attestation attestation = new Attestation(par, entrees(), demande());
        nouvelleAttestation = Optional.of(attestation);
        return attestation;
    }

    /**
     * Solde le reliquat attendu avec un motif (VF-91) : plus rien n'est attendu de la commande ; l'attestation ne change pas.
     *
     * @throws AucunReliquat si la réception n'est pas attestée avec son reliquat attendu
     */
    public void solderReliquat(MotifSoldeReliquat motif, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.reliquat() != Reliquat.ATTENDU) {
            throw new AucunReliquat();
        }
        SoldeReliquat solde = new SoldeReliquat(motif, new Acte(modification.auteur(), modification.le()));
        suivi = new Suivi(EtatReception.ATTESTEE, suivante, suivi.attestee(), suivi.constats(), Reliquat.SOLDE, Optional.of(solde));
        nouveauSolde = Optional.of(solde);
    }

    /**
     * Photo de la non-conformité d'un article (VF-91, EF-39) : la réception est en cours, l'article attendu, son dernier constat non
     * conforme, et il a moins de {@value #PHOTOS_MAXIMUM} photos.
     *
     * @throws ReceptionAttesteeFigee si la réception est attestée
     * @throws LigneIntrouvable       si la denrée n'est pas attendue
     * @throws PhotoSansNonConformite si l'article n'est pas constaté non conforme
     * @throws PlafondPhotos          si l'article a déjà toutes ses photos
     */
    public PhotoNonConformite photographier(DenreeId denree, PhotoNonConformite.Deposee deposee, int dejaJointes) {
        if (suivi.etat() == EtatReception.ATTESTEE) {
            throw new ReceptionAttesteeFigee();
        }
        article(denree);
        if (Optional.ofNullable(constats.get(denree)).flatMap(saisi -> saisi.constat().retour()).isEmpty()) {
            throw new PhotoSansNonConformite();
        }
        if (dejaJointes >= PHOTOS_MAXIMUM) {
            throw new PlafondPhotos();
        }
        PhotoAdmise admise = deposee.admise();
        return new PhotoNonConformite(deposee.id(), locataire, id, denree,
                new PhotoNonConformite.Fichier(admise.format(), admise.taille(), admise.empreinte()), deposee.par());
    }

    /** Articles qui restent à livrer après les constats (attendu − livré, au moins zéro), aux quantités restantes (VF-91). */
    public List<ArticleAttendu> articlesRestants() {
        return entete.articles().stream().map(article -> article.attendant(restante(article)))
                .filter(article -> article.commande().quantite().signum() > 0).toList();
    }

    /** Quantité restant à livrer d'un article : tout ce qui est attendu tant qu'il n'est pas constaté. */
    public BigDecimal restante(ArticleAttendu article) {
        return Optional.ofNullable(constats.get(article.denree())).map(saisi -> article.restante(saisi.constat()))
                .orElse(article.commande().quantite());
    }

    private Revision exigerEnCours(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() == EtatReception.ATTESTEE) {
            throw new ReceptionAttesteeFigee();
        }
        return suivante;
    }

    /** La denrée substituée est attendue ailleurs dans la réception, ou déjà substituée au constat d'un autre article. */
    private boolean dejaAttendue(DenreeId constatee, DenreeId substitut) {
        return entete.articles().stream().anyMatch(article -> article.denree().equals(substitut))
                || constats.values().stream().filter(saisi -> !saisi.denree().equals(constatee))
                .flatMap(saisi -> saisi.constat().substitution().flatMap(Substitution::produit).stream())
                .anyMatch(produit -> produit.denree().equals(substitut));
    }

    private ArticleAttendu article(DenreeId denree) {
        return entete.articles().stream().filter(article -> article.denree().equals(denree)).findFirst()
                .orElseThrow(LigneIntrouvable::new);
    }

    private List<EntreeRecue> entrees() {
        return entete.articles().stream().flatMap(article -> article.entree(constats.get(article.denree()).constat()).stream()).toList();
    }

    private Optional<DemandeRemboursement> demande() {
        List<RetourFournisseur> retours = entete.articles().stream()
                .flatMap(article -> article.retour(constats.get(article.denree()).constat()).stream()).toList();
        if (retours.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new DemandeRemboursement(NumeroDemandeRemboursement.de(entete.origine().numero(), entete.rang()), retours));
    }

    public ReceptionId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Entete entete() {
        return entete;
    }

    public Suivi suivi() {
        return suivi;
    }

    public EtatReception etat() {
        return suivi.etat();
    }

    public Revision revision() {
        return suivi.revision();
    }

    public Reliquat reliquat() {
        return suivi.reliquat();
    }

    public int rang() {
        return entete.rang();
    }

    /** Constats ajoutés depuis le chargement, dans l'ordre de la saisie (à écrire au journal). */
    public List<ConstatSaisi> nouveauxConstats() {
        return List.copyOf(nouveaux);
    }

    /** L'attestation faite depuis le chargement, à enregistrer avec sa demande de remboursement. */
    public Optional<Attestation> nouvelleAttestation() {
        return nouvelleAttestation;
    }

    /** Le solde du reliquat fait depuis le chargement, à enregistrer (VF-91). */
    public Optional<SoldeReliquat> nouveauSolde() {
        return nouveauSolde;
    }
}
