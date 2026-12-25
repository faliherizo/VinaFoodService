package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Annulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Confirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CycleCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.CommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.LigneCommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneCommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ApprovisionnementPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009, 0189) dans la portée du tenant ({@link PorteeLocataire} avant tout appel, dans la même
 * transaction) : la commande puis ses lignes insérées par {@code persist} ; suivi par une mise à jour HQL conditionnelle sur la version
 * lue, puis les quantités commandées qui ont changé, dans la même transaction (ADR 0040, 0122). Les mises à jour HQL ne citent que les
 * colonnes que le rôle applicatif peut modifier. Les quantités d'une commande envoyée ne changent que par avenant : l'avenant est inscrit
 * avant (VF-92), le déclencheur des lignes le vérifie.
 */
@Repository
public class CommandeRepositoryAdaptateur implements CommandeRepository {

    /** Suivi d'une commande sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    private static final String MISE_A_JOUR_COMMANDE = """
            update CommandeJpa c set c.etat = :etat, c.version = :version, c.modifiePar = :par, c.modifieLe = :le,
            c.soumisPar = :soumisPar, c.soumisLe = :soumisLe, c.decidePar = :decidePar, c.decideLe = :decideLe,
            c.commentaireRetour = :commentaire, c.envoyeeLe = :envoyeeLe, c.avenant = :avenant, c.confirmeePar = :confirmeePar,
            c.confirmeeLe = :confirmeeLe, c.confirmationOrigine = :origine, c.annuleePar = :annuleePar, c.annuleeLe = :annuleeLe,
            c.motifAnnulation = :motifAnnulation, c.echecCourrielLe = :echecCourriel, c.echecApiLe = :echecApi
            where c.locataireId = :locataire and c.id = :id and c.version = :versionLue
            """;
    /** Quantité commandée d'une ligne dont la valeur a changé (le déclencheur refuse toute ligne d'une commande non brouillon). */
    private static final String MISE_A_JOUR_LIGNE = """
            update LigneCommandeJpa l set l.commandee = :commandee
            where l.locataireId = :locataire and l.commandeId = :commande and l.denreeId = :denree and l.commandee <> :commandee
            """;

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

    /** La commande, puis ses lignes : l'ordre d'insertion suit celui des appels (clé étrangère des lignes). */
    @Override
    @Transactional
    public void ajouter(CommandeFournisseur commande) {
        portee.appliquer(commande.locataire());
        CommandeJpa entete = ApprovisionnementPersistanceMappeur.entite(commande);
        List<LigneCommandeJpa> contenu = commande.lignes().stream().map(ligne -> ApprovisionnementPersistanceMappeur.entite(commande, ligne))
                .toList();
        entites.persist(entete);
        contenu.forEach(entites::persist);
        entites.flush();
        // Les suivis s'écrivent en HQL : une entité restée en session y serait périmée.
        entites.detach(entete);
        contenu.forEach(entites::detach);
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
        commande.lignes().forEach(ligne -> ecrireQuantite(commande, ligne));
        // Une entité lue plus tôt dans la transaction serait périmée : la relecture doit voir la base.
        entites.flush();
        entites.clear();
    }

    private int ecrireSuivi(CommandeFournisseur commande, VersionAgregat versionLue) {
        Revision revision = commande.revision();
        Validation validation = commande.suivi().validation();
        return lierCycle(entites.createQuery(MISE_A_JOUR_COMMANDE), commande.cycle()).setParameter("etat", commande.etat().name())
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

    /** Avenant courant, confirmation, annulation et échecs d'envoi (VF-92). */
    private static Query lierCycle(Query requete, CycleCommandeFournisseur cycle) {
        Optional<Confirmation> confirmation = cycle.confirmation();
        Optional<Annulation> annulation = cycle.annulation();
        return requete.setParameter("avenant", cycle.avenant())
                .setParameter("confirmeePar", confirmation.map(confirmee -> confirmee.acte().par().sujet()).orElse(null))
                .setParameter("confirmeeLe", confirmation.map(confirmee -> confirmee.acte().le()).orElse(null))
                .setParameter("origine", confirmation.map(confirmee -> confirmee.origine().name()).orElse(null))
                .setParameter("annuleePar", annulation.map(annulee -> annulee.acte().par().sujet()).orElse(null))
                .setParameter("annuleeLe", annulation.map(annulee -> annulee.acte().le()).orElse(null))
                .setParameter("motifAnnulation", annulation.map(annulee -> annulee.motif().valeur()).orElse(null))
                .setParameter("echecCourriel", cycle.echecs().courriel().orElse(null))
                .setParameter("echecApi", cycle.echecs().api().orElse(null));
    }

    private void ecrireQuantite(CommandeFournisseur commande, LigneCommandeFournisseur ligne) {
        entites.createQuery(MISE_A_JOUR_LIGNE).setParameter("locataire", commande.locataire().valeur())
                .setParameter("commande", commande.id().valeur()).setParameter("denree", ligne.denree().valeur())
                .setParameter("commandee", ligne.commandee().valeur()).executeUpdate();
    }
}
