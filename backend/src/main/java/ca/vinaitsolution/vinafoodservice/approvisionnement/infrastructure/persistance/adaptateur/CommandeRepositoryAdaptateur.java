package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.CommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.LigneCommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ApprovisionnementPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql.ApprovisionnementSql;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant ({@link PorteeLocataire} avant tout appel, dans la même
 * transaction) : insertions natives de la commande et de ses lignes ; suivi par une mise à jour conditionnelle sur la version lue,
 * puis les quantités commandées qui ont changé, dans la même transaction (ADR 0040, 0122).
 */
@Repository
public class CommandeRepositoryAdaptateur implements CommandeRepository {

    private final CommandeDepot commandes;
    private final LigneCommandeDepot lignes;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Les deux dépôts de l'agrégat. */
    public record Depots(CommandeDepot commandes, LigneCommandeDepot lignes) {
    }

    public CommandeRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.commandes = depots.commandes();
        this.lignes = depots.lignes();
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(CommandeFournisseur commande) {
        portee.appliquer(commande.locataire());
        CommandeFournisseur.Entete entete = commande.entete();
        entites.createNativeQuery(ApprovisionnementSql.INSERTION_COMMANDE).setParameter("locataire", commande.locataire().valeur())
                .setParameter("id", commande.id().valeur()).setParameter("numero", entete.numero().valeur())
                .setParameter("site", entete.site().valeur()).setParameter("fournisseur", entete.fournisseur().valeur())
                .setParameter("du", entete.livraison().periode().du()).setParameter("au", entete.livraison().periode().au())
                .setParameter("livraison", entete.livraison().prevueLe()).setParameter("etat", commande.etat().name())
                .setParameter("version", commande.revision().version().numero()).setParameter("par", commande.preparation().par().sujet())
                .setParameter("le", commande.preparation().le()).executeUpdate();
        commande.lignes().forEach(ligne -> inserer(commande, ligne));
    }

    private void inserer(CommandeFournisseur commande, LigneCommandeFournisseur ligne) {
        LigneCommandeFournisseur.Article article = ligne.article();
        entites.createNativeQuery(ApprovisionnementSql.INSERTION_LIGNE).setParameter("locataire", commande.locataire().valeur())
                .setParameter("commande", commande.id().valeur()).setParameter("denree", article.denree().valeur())
                .setParameter("nom", article.nom()).setParameter("unite", article.unite().valeur()).setParameter("article", article.id().valeur())
                .setParameter("code", article.conditionnement().codeProduit()).setParameter("format", article.conditionnement().format())
                .setParameter("facteur", article.conditionnement().facteur()).setParameter("menus", ligne.besoin().menus())
                .setParameter("stock", ligne.besoin().stock()).setParameter("attente", ligne.besoin().enAttente())
                .setParameter("proposee", ligne.proposee()).setParameter("commandee", ligne.commandee().valeur())
                .setParameter("prix", ligne.prix()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CommandeFournisseur> charger(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return commandes.findByLocataireIdAndId(locataire.valeur(), commande.valeur()).map(ligne -> ApprovisionnementPersistanceMappeur
                .commande(ligne, lignes.findByLocataireIdAndCommandeIdOrderByDenreeNomAscDenreeIdAsc(locataire.valeur(), commande.valeur())));
    }

    @Override
    @Transactional
    public void enregistrer(CommandeFournisseur commande, VersionAgregat versionLue) {
        portee.appliquer(commande.locataire());
        if (ecrireSuivi(commande, versionLue) == 0) {
            entites.clear();
            throw charger(commande.locataire(), commande.id()).map(CommandeFournisseur::revision).orElse(commande.revision()).concurrente();
        }
        commande.lignes().forEach(ligne -> entites.createNativeQuery(ApprovisionnementSql.MISE_A_JOUR_LIGNE)
                .setParameter("locataire", commande.locataire().valeur()).setParameter("commande", commande.id().valeur())
                .setParameter("denree", ligne.denree().valeur()).setParameter("commandee", ligne.commandee().valeur()).executeUpdate());
        entites.flush();
        entites.clear();
    }

    private int ecrireSuivi(CommandeFournisseur commande, VersionAgregat versionLue) {
        Revision revision = commande.revision();
        Validation validation = commande.suivi().validation();
        return entites.createNativeQuery(ApprovisionnementSql.MISE_A_JOUR_COMMANDE).setParameter("etat", commande.etat().name())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow())
                .setParameter("le", revision.le())
                .setParameter("soumisPar", validation.soumission().map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("soumisLe", validation.soumission().map(Acte::le).orElse(null))
                .setParameter("decidePar", validation.decision().map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("decideLe", validation.decision().map(Acte::le).orElse(null))
                .setParameter("commentaire", validation.commentaire().map(Commentaire::valeur).orElse(null))
                .setParameter("envoyeeLe", commande.suivi().envoyeeLe().orElse(null))
                .setParameter("locataire", commande.locataire().valeur()).setParameter("id", commande.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
    }
}
