package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneCommandeJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Entités JPA ⇄ agrégat d'une commande et projections de lecture (ADR 0003 : les lectures ne passent pas par l'agrégat). */
public final class ApprovisionnementPersistanceMappeur {

    private ApprovisionnementPersistanceMappeur() {
    }

    /** Commande préparée → ligne à insérer. */
    public static CommandeJpa entite(CommandeFournisseur commande) {
        CommandeFournisseur.Entete entete = commande.entete();
        CommandeFournisseur.Livraison livraison = entete.livraison();
        return new CommandeJpa(new CommandeJpa.Cle(commande.locataire().valeur(), commande.id().valeur()),
                new CommandeJpa.Entete(entete.numero().valeur(), entete.site().valeur(), entete.fournisseur().valeur(), commande.etat().name()),
                new CommandeJpa.Livraison(livraison.periode().du(), livraison.periode().au(), livraison.prevueLe()),
                new CommandeJpa.Preparation(commande.revision().version().numero(), commande.preparation().par().sujet(),
                        commande.preparation().le()));
    }

    /** Ligne de la commande → ligne à insérer. */
    public static LigneCommandeJpa entite(CommandeFournisseur commande, LigneCommandeFournisseur ligne) {
        LigneCommandeFournisseur.Article article = ligne.article();
        Conditionnement conditionnement = article.conditionnement();
        return new LigneCommandeJpa(new LigneCommandeJpa.Cle(commande.locataire().valeur(), commande.id().valeur(), article.denree().valeur()),
                new LigneCommandeJpa.Denree(article.nom(), article.unite().valeur()),
                new LigneCommandeJpa.Article(article.id().valeur(), conditionnement.codeProduit(), conditionnement.format(),
                        conditionnement.facteur()),
                new LigneCommandeJpa.Quantites(ligne.besoin().menus(), ligne.besoin().stock(), ligne.besoin().enAttente(), ligne.proposee(),
                        ligne.commandee().valeur(), ligne.prix()));
    }

    public static CommandeFournisseur commande(CommandeJpa ligne, List<LigneCommandeJpa> lignes) {
        CommandeFournisseur.Entete entete = new CommandeFournisseur.Entete(new NumeroCommandeFournisseur(ligne.numero()), new SiteId(ligne.siteId()),
                new FournisseurId(ligne.fournisseurId()), new CommandeFournisseur.Livraison(new PeriodeBesoins(ligne.periodeDu(), ligne.periodeAu()),
                ligne.livraisonLe()));
        Revision revision = new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe());
        Validation validation = new Validation(acte(ligne.soumisPar(), ligne.soumisLe()), acte(ligne.decidePar(), ligne.decideLe()),
                Optional.ofNullable(ligne.commentaireRetour()).map(Commentaire::new));
        CommandeFournisseur.Suivi suivi = new CommandeFournisseur.Suivi(EtatCommandeFournisseur.valueOf(ligne.etat()), revision, validation,
                Optional.ofNullable(ligne.envoyeeLe()));
        return new CommandeFournisseur(new CommandeId(ligne.id()), new LocataireId(ligne.locataireId()), entete,
                new CommandeFournisseur.Contenu(new Acte(new Acteur(ligne.preparePar()), ligne.prepareLe()), suivi,
                        lignes.stream().map(ApprovisionnementPersistanceMappeur::ligne).toList()));
    }

    static LigneCommandeFournisseur ligne(LigneCommandeJpa ligne) {
        return new LigneCommandeFournisseur(new LigneCommandeFournisseur.Article(new DenreeId(ligne.denreeId()), ligne.denreeNom(), new UniteId(ligne.uniteId()),
                new ArticleId(ligne.articleId()), new Conditionnement(ligne.codeProduit(), ligne.format(), ligne.facteur())),
                new Besoin.Quantites(ligne.besoinMenus(), ligne.stock(), ligne.enAttente()), ligne.proposee(),
                new QuantiteCommandee(ligne.commandee()), ligne.prix());
    }

    public static CommandeVue vue(CommandeJpa ligne, int lignes, BigDecimal montant) {
        return new CommandeVue(ligne.id(), ligne.numero(), new CommandeVue.Destination(ligne.siteId(), Optional.empty(),
                ligne.fournisseurId(), Optional.empty()), ligne.livraisonLe(), new CommandeVue.Bilan(ligne.etat(), montant, lignes));
    }

    public static CommandeDetailVue detail(CommandeJpa ligne, List<LigneCommandeJpa> lignes) {
        List<LigneCommandeVue> vues = lignes.stream().map(ApprovisionnementPersistanceMappeur::ligneVue).toList();
        BigDecimal montant = vues.stream().map(vue -> vue.commandee().montant()).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        CommandeDetailVue.Decision decision = new CommandeDetailVue.Decision(acteVue(ligne.decidePar(), ligne.decideLe()),
                Optional.ofNullable(ligne.commentaireRetour()), Optional.ofNullable(ligne.envoyeeLe()));
        return new CommandeDetailVue(vue(ligne, vues.size(), montant), new CommandeDetailVue.Periode(ligne.periodeDu(), ligne.periodeAu()),
                new CommandeDetailVue.Suivi(ligne.version(), new CommandeDetailVue.Acte(ligne.preparePar(), ligne.prepareLe()),
                        acteVue(ligne.soumisPar(), ligne.soumisLe()), decision), vues);
    }

    static LigneCommandeVue ligneVue(LigneCommandeJpa ligne) {
        LigneCommandeFournisseur domaine = ligne(ligne);
        return new LigneCommandeVue(new LigneCommandeVue.Denree(ligne.denreeId(), ligne.denreeNom(), ligne.uniteId()),
                new LigneCommandeVue.Article(ligne.articleId(), ligne.codeProduit(), ligne.format(), ligne.facteur()),
                new LigneCommandeVue.Besoin(ligne.besoinMenus(), ligne.stock(), ligne.enAttente(), domaine.besoin().net()),
                new LigneCommandeVue.Commandee(ligne.proposee(), ligne.commandee(), ligne.prix(), domaine.montant()));
    }

    private static Optional<Acte> acte(String par, Instant le) {
        return Optional.ofNullable(par).map(sujet -> new Acte(new Acteur(sujet), le));
    }

    private static Optional<CommandeDetailVue.Acte> acteVue(String par, Instant le) {
        return Optional.ofNullable(par).map(sujet -> new CommandeDetailVue.Acte(sujet, le));
    }
}
