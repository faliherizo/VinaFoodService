package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ArticlesAConstater;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonEnvoyee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionAttesteeFigee;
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
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroDemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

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
 * remboursement. Chaque écriture succède à la version lue (ADR 0040).
 */
public final class Reception {

    private final ReceptionId id;
    private final LocataireId locataire;
    private final Entete entete;
    private Suivi suivi;
    private final Map<DenreeId, ConstatSaisi> constats;
    private final List<ConstatSaisi> nouveaux = new ArrayList<>();
    private Optional<Attestation> nouvelleAttestation = Optional.empty();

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

    /** Ce qui ne change plus après le commencement : origine, bon, articles attendus, commencement. */
    public record Entete(Origine origine, Bon bon, List<ArticleAttendu> articles, Acte commencee) {

        public Entete {
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(bon, "bon");
            articles = List.copyOf(articles);
            Objects.requireNonNull(commencee, "commencee");
        }
    }

    /** État, version courante, attestation (qui, quand) et derniers constats. */
    public record Suivi(EtatReception etat, Revision revision, Optional<Acte> attestee, List<ConstatSaisi> constats) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(attestee, "attestee");
            constats = List.copyOf(constats);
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
     * Constate un article : le constat s'ajoute et remplace le précédent de la même denrée.
     *
     * @throws ReceptionAttesteeFigee si la réception est attestée
     * @throws LigneIntrouvable       si la denrée n'est pas commandée
     */
    public void constater(DenreeId denree, ConstatArticle constat, Modification modification) {
        Revision suivante = exigerEnCours(modification);
        article(denree);
        ConstatSaisi saisi = new ConstatSaisi(denree, constat, new Acte(modification.auteur(), modification.le()));
        constats.put(denree, saisi);
        nouveaux.add(saisi);
        suivi = new Suivi(suivi.etat(), suivante, suivi.attestee(), List.copyOf(constats.values()));
    }

    /**
     * Atteste la réception : elle se fige ; rend ce qui entre en inventaire et la demande de remboursement des retours.
     *
     * @throws ReceptionAttesteeFigee si elle l'est déjà
     * @throws ArticlesAConstater     si un article commandé n'a pas été constaté
     */
    public Attestation attester(Modification modification) {
        Revision suivante = exigerEnCours(modification);
        if (entete.articles().stream().anyMatch(article -> !constats.containsKey(article.denree()))) {
            throw new ArticlesAConstater();
        }
        Acte par = new Acte(modification.auteur(), modification.le());
        suivi = new Suivi(EtatReception.ATTESTEE, suivante, Optional.of(par), suivi.constats());
        Attestation attestation = new Attestation(par, entrees(), demande());
        nouvelleAttestation = Optional.of(attestation);
        return attestation;
    }

    private Revision exigerEnCours(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (suivi.etat() == EtatReception.ATTESTEE) {
            throw new ReceptionAttesteeFigee();
        }
        return suivante;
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
        return Optional.of(new DemandeRemboursement(NumeroDemandeRemboursement.de(entete.origine().numero()), retours));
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

    /** Constats ajoutés depuis le chargement, dans l'ordre de la saisie (à écrire au journal). */
    public List<ConstatSaisi> nouveauxConstats() {
        return List.copyOf(nouveaux);
    }

    /** L'attestation faite depuis le chargement, à enregistrer avec sa demande de remboursement. */
    public Optional<Attestation> nouvelleAttestation() {
        return nouvelleAttestation;
    }
}
