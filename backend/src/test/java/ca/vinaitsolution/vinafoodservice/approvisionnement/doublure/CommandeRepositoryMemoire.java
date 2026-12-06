package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Commandes en mémoire, écrites et lues : mêmes refus et mêmes filtres que l'adaptateur PostgreSQL (contrat partagé). */
public final class CommandeRepositoryMemoire implements CommandeRepository, CommandeLecture {

    private final Map<CommandeId, CommandeFournisseur> commandes = new LinkedHashMap<>();

    @Override
    public void ajouter(CommandeFournisseur commande) {
        commandes.put(commande.id(), copie(commande));
    }

    @Override
    public Optional<CommandeFournisseur> charger(LocataireId locataire, CommandeId commande) {
        return Optional.ofNullable(commandes.get(commande)).filter(trouvee -> trouvee.locataire().equals(locataire)).map(
                CommandeRepositoryMemoire::copie);
    }

    @Override
    public void enregistrer(CommandeFournisseur commande, VersionAgregat versionLue) {
        CommandeFournisseur courante = commandes.get(commande.id());
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        commandes.put(commande.id(), copie(commande));
    }

    @Override
    public Page<CommandeVue> commandes(LocataireId locataire, CriteresCommandes criteres, Pagination pagination) {
        List<CommandeVue> retenues = commandes.values().stream().filter(commande -> commande.locataire().equals(locataire))
                .filter(retenue(criteres)).sorted(Comparator.comparing((CommandeFournisseur commande) -> commande.preparation().le())
                        .reversed().thenComparing(commande -> commande.id().valeur())).map(CommandeRepositoryMemoire::vue).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    private static Predicate<CommandeFournisseur> retenue(CriteresCommandes criteres) {
        CriteresCommandes.Filtres filtres = criteres.filtres();
        Predicate<CommandeFournisseur> filtre = commande -> filtres.site().map(commande.entete().site()::equals).orElse(true)
                && filtres.fournisseur().map(commande.entete().fournisseur()::equals).orElse(true)
                && filtres.etat().map(commande.etat()::equals).orElse(true);
        if (criteres.fournisseurRattache().isPresent()) {
            return filtre.and(commande -> commande.entete().fournisseur().equals(criteres.fournisseurRattache().get())
                    && commande.etat() == EtatCommandeFournisseur.ENVOYEE);
        }
        return filtre.and(commande -> criteres.sites().map(sites -> sites.contains(commande.entete().site())).orElse(true));
    }

    @Override
    public Optional<CommandeDetailVue> commande(LocataireId locataire, CommandeId commande) {
        return charger(locataire, commande).map(CommandeRepositoryMemoire::detail);
    }

    private static CommandeVue vue(CommandeFournisseur commande) {
        CommandeFournisseur.Entete entete = commande.entete();
        return new CommandeVue(commande.id().valeur(), entete.numero().valeur(), new CommandeVue.Destination(entete.site().valeur(),
                Optional.empty(), entete.fournisseur().valeur(), Optional.empty()), entete.livraison().prevueLe(),
                new CommandeVue.Bilan(commande.etat().name(), commande.montant(), commande.lignes().size()));
    }

    private static CommandeDetailVue detail(CommandeFournisseur commande) {
        Validation validation = commande.suivi().validation();
        return new CommandeDetailVue(vue(commande), new CommandeDetailVue.Periode(commande.entete().livraison().periode().du(),
                commande.entete().livraison().periode().au()), new CommandeDetailVue.Suivi(commande.revision().version().numero(),
                acte(commande.preparation()), validation.soumission().map(CommandeRepositoryMemoire::acte),
                new CommandeDetailVue.Decision(validation.decision().map(CommandeRepositoryMemoire::acte),
                        validation.commentaire().map(Commentaire::valeur), commande.suivi().envoyeeLe())),
                commande.lignes().stream().sorted(Comparator.comparing((LigneCommandeFournisseur ligne) -> ligne.article().nom())
                        .thenComparing(ligne -> ligne.denree().valeur())).map(CommandeRepositoryMemoire::ligne).toList());
    }

    private static CommandeDetailVue.Acte acte(Acte acte) {
        return new CommandeDetailVue.Acte(acte.par().sujet(), acte.le());
    }

    private static LigneCommandeVue ligne(LigneCommandeFournisseur ligne) {
        LigneCommandeFournisseur.Article article = ligne.article();
        return new LigneCommandeVue(new LigneCommandeVue.Denree(article.denree().valeur(), article.nom(), article.unite().valeur()),
                new LigneCommandeVue.Article(article.id().valeur(), article.conditionnement().codeProduit(),
                        article.conditionnement().format(), article.conditionnement().facteur()),
                new LigneCommandeVue.Besoin(ligne.besoin().menus(), ligne.besoin().stock(), ligne.besoin().enAttente(), ligne.besoin().net()),
                new LigneCommandeVue.Commandee(ligne.proposee(), ligne.commandee().valeur(), ligne.prix(), ligne.montant()));
    }

    /** Copie indépendante : l'agrégat relu ne partage pas son état avec celui que l'appelant modifie ensuite. */
    private static CommandeFournisseur copie(CommandeFournisseur commande) {
        return new CommandeFournisseur(commande.id(), commande.locataire(), commande.entete(),
                new CommandeFournisseur.Contenu(commande.preparation(), commande.suivi(), commande.lignes()));
    }

}
