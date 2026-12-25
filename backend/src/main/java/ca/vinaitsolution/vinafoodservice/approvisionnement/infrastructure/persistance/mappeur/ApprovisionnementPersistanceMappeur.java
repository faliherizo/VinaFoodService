package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Annulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Confirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CycleCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EchecsEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LivraisonsRecues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAnnulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OrigineConfirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.AvenantCommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneAvenantJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneCommandeJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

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
                new CommandeFournisseur.Contenu(new Acte(new Acteur(ligne.preparePar()), ligne.prepareLe()), suivi, cycle(ligne),
                        lignes.stream().map(ApprovisionnementPersistanceMappeur::ligne).toList()));
    }

    /** Avenant courant, confirmation, annulation et échecs d'envoi lus de la ligne de la commande (VF-92). */
    static CycleCommandeFournisseur cycle(CommandeJpa ligne) {
        Optional<Confirmation> confirmation = acte(ligne.confirmeePar(), ligne.confirmeeLe())
                .map(acte -> new Confirmation(OrigineConfirmation.valueOf(ligne.confirmationOrigine()), acte));
        Optional<Annulation> annulation = acte(ligne.annuleePar(), ligne.annuleeLe())
                .map(acte -> new Annulation(new MotifAnnulation(ligne.motifAnnulation()), acte));
        return new CycleCommandeFournisseur(ligne.avenant(), confirmation, annulation,
                new EchecsEnvoi(Optional.ofNullable(ligne.echecCourrielLe()), Optional.ofNullable(ligne.echecApiLe())));
    }

    /** Avenant → ligne à insérer. */
    public static AvenantCommandeJpa entite(CommandeFournisseur commande, Avenant avenant) {
        return new AvenantCommandeJpa(new AvenantCommandeJpa.Cle(commande.locataire().valeur(), avenant.id().valeur()), commande.id().valeur(),
                new AvenantCommandeJpa.Contenu(avenant.numero(), avenant.motif().valeur(), avenant.acte().par().sujet(), avenant.acte().le()));
    }

    /** Lignes changées d'un avenant → lignes à insérer. */
    public static List<LigneAvenantJpa> lignes(CommandeFournisseur commande, Avenant avenant) {
        return avenant.changements().stream().map(changement -> new LigneAvenantJpa(new LigneAvenantJpa.Cle(commande.locataire().valeur(),
                avenant.id().valeur(), changement.denree().valeur()), changement.avant().valeur(), changement.apres().valeur())).toList();
    }

    static LigneCommandeFournisseur ligne(LigneCommandeJpa ligne) {
        return new LigneCommandeFournisseur(new LigneCommandeFournisseur.Article(new DenreeId(ligne.denreeId()), ligne.denreeNom(), new UniteId(ligne.uniteId()),
                new ArticleId(ligne.articleId()), new Conditionnement(ligne.codeProduit(), ligne.format(), ligne.facteur())),
                new Besoin.Quantites(ligne.besoinMenus(), ligne.stock(), ligne.enAttente()), ligne.proposee(),
                new QuantiteCommandee(ligne.commandee()), ligne.prix());
    }

    /** Nombre de lignes, montant et réceptions attestées d'une commande lue. */
    public record Bilan(int lignes, BigDecimal montant, LivraisonsRecues livraisons) {
    }

    public static CommandeVue vue(CommandeJpa ligne, Bilan bilan) {
        StatutCommandeFournisseur statut = StatutCommandeFournisseur.de(EtatCommandeFournisseur.valueOf(ligne.etat()),
                ligne.echecCourrielLe() != null || ligne.echecApiLe() != null, bilan.livraisons());
        return new CommandeVue(ligne.id(), ligne.numero(), new CommandeVue.Destination(ligne.siteId(), Optional.empty(),
                ligne.fournisseurId(), Optional.empty()), ligne.livraisonLe(),
                new CommandeVue.Bilan(ligne.etat(), bilan.montant(), bilan.lignes(), statut.name()));
    }

    public static CommandeDetailVue detail(CommandeJpa ligne, List<LigneCommandeJpa> lignes, LivraisonsRecues livraisons) {
        List<LigneCommandeVue> vues = lignes.stream().map(ApprovisionnementPersistanceMappeur::ligneVue).toList();
        BigDecimal montant = vues.stream().map(vue -> vue.commandee().montant()).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        CommandeDetailVue.Decision decision = new CommandeDetailVue.Decision(acteVue(ligne.decidePar(), ligne.decideLe()),
                Optional.ofNullable(ligne.commentaireRetour()), Optional.ofNullable(ligne.envoyeeLe()));
        return new CommandeDetailVue(vue(ligne, new Bilan(vues.size(), montant, livraisons)),
                new CommandeDetailVue.Periode(ligne.periodeDu(), ligne.periodeAu()),
                new CommandeDetailVue.Suivi(ligne.version(), new CommandeDetailVue.Acte(ligne.preparePar(), ligne.prepareLe()),
                        acteVue(ligne.soumisPar(), ligne.soumisLe()), decision), vues, cycleVue(ligne));
    }

    /** Avenant courant, confirmation, annulation et échecs d'envoi, tels que lus (l'historique s'ajoute ensuite). */
    static CommandeDetailVue.Cycle cycleVue(CommandeJpa ligne) {
        CycleCommandeFournisseur cycle = cycle(ligne);
        List<CommandeDetailVue.EchecEnvoi> echecs = cycle.echecs().canaux().stream().sorted()
                .map(canal -> new CommandeDetailVue.EchecEnvoi(canal.name(), cycle.echecs().de(canal).orElseThrow())).toList();
        return new CommandeDetailVue.Cycle(cycle.avenant(),
                cycle.confirmation().map(confirmee -> new CommandeDetailVue.Confirmation(confirmee.origine().name(), acteVue(confirmee.acte()))),
                cycle.annulation().map(annulee -> new CommandeDetailVue.Annulation(annulee.motif().valeur(), acteVue(annulee.acte()))),
                echecs, List.of());
    }

    /** Avenant lu, ses lignes changées nommées par la denrée de la commande. */
    public static CommandeDetailVue.AvenantVue avenant(AvenantCommandeJpa avenant, List<LigneAvenantJpa> lignes, Map<UUID, String> noms) {
        return new CommandeDetailVue.AvenantVue(avenant.numero(), avenant.motif(), new CommandeDetailVue.Acte(avenant.emisPar(),
                avenant.emisLe()), lignes.stream().map(ligne -> new CommandeDetailVue.Changement(ligne.denreeId(),
                noms.getOrDefault(ligne.denreeId(), ""), ligne.avant(), ligne.apres())).toList());
    }

    private static CommandeDetailVue.Acte acteVue(Acte acte) {
        return new CommandeDetailVue.Acte(acte.par().sujet(), acte.le());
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
