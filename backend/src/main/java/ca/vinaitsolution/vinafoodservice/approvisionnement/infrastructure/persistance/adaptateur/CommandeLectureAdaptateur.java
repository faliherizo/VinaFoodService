package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.CommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.LigneCommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ApprovisionnementPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Projections des commandes (ADR 0003) en HQL (ADR 0189) : page filtrée par les critères (clauses fixes, paramètres liés), bilans des
 * commandes de la page en une requête ; détail et lignes lus sans l'agrégat.
 */
@Repository
public class CommandeLectureAdaptateur implements CommandeLecture {

    /** Nombre de lignes et montant (somme des lignes arrondies au cent) des commandes d'une page. */
    private static final String BILANS = """
            select l.commandeId, count(*), sum(round(l.commandee * l.prix, 2)) from LigneCommandeJpa l
            where l.locataireId = :locataire and l.commandeId in (:commandes) group by l.commandeId
            """;
    /** Liste des commandes : clauses fixes ajoutées selon les filtres présents, paramètres liés. */
    private static final String COMMANDES = "from CommandeJpa c where c.locataireId = :locataire";
    private static final String FILTRE_SITE = " and c.siteId = :site";
    private static final String FILTRE_SITES = " and c.siteId in :sites";
    private static final String FILTRE_FOURNISSEUR = " and c.fournisseurId = :fournisseur";
    private static final String FILTRE_ETAT = " and c.etat = :etat";
    private static final String FILTRE_RATTACHE = " and c.fournisseurId = :rattache and c.etat = 'ENVOYEE'";
    private static final String ORDRE = " order by c.prepareLe desc, c.id asc";
    /** Bilan d'une commande sans ligne lue (aucune ne l'est : une commande a toujours une ligne) : 0 ligne, 0,00 $. */
    private static final Object[] SANS_LIGNE = {null, 0L, BigDecimal.ZERO};

    private final CommandeDepot commandes;
    private final LigneCommandeDepot lignes;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CommandeLectureAdaptateur(CommandeRepositoryAdaptateur.Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.commandes = depots.commandes();
        this.lignes = depots.lignes();
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CommandeVue> commandes(LocataireId locataire, CriteresCommandes criteres, Pagination pagination) {
        portee.appliquer(locataire);
        if (criteres.fournisseurRattache().isEmpty() && criteres.sites().filter(Set::isEmpty).isPresent()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        Requete requete = requete(locataire, criteres);
        long total = requete.lier(entites.createQuery("select count(*) " + requete.jpql(), Long.class)).getSingleResult();
        List<CommandeJpa> page = requete.lier(entites.createQuery("select c " + requete.jpql() + ORDRE,
                CommandeJpa.class)).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        Map<UUID, Object[]> bilans = bilans(locataire, page);
        return new Page<>(page.stream().map(ligne -> vue(ligne, bilans.getOrDefault(ligne.id(), SANS_LIGNE))).toList(), pagination.page(),
                pagination.taille(), total);
    }

    private static CommandeVue vue(CommandeJpa ligne, Object[] bilan) {
        return ApprovisionnementPersistanceMappeur.vue(ligne, ((Number) bilan[1]).intValue(), ((BigDecimal) bilan[2]).setScale(2));
    }

    private Map<UUID, Object[]> bilans(LocataireId locataire, List<CommandeJpa> page) {
        Map<UUID, Object[]> bilans = new HashMap<>();
        if (page.isEmpty()) {
            return bilans;
        }
        for (Object[] colonnes : entites.createQuery(BILANS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", page.stream().map(CommandeJpa::id).toList()).getResultList()) {
            bilans.put((UUID) colonnes[0], colonnes);
        }
        return bilans;
    }

    /** JPQL composé de clauses fixes et liaisons de ses paramètres. */
    private record Requete(String jpql, List<Consumer<TypedQuery<?>>> liaisons) {

        <T> TypedQuery<T> lier(TypedQuery<T> requete) {
            liaisons.forEach(liaison -> liaison.accept(requete));
            return requete;
        }
    }

    private static Requete requete(LocataireId locataire, CriteresCommandes criteres) {
        StringBuilder jpql = new StringBuilder(COMMANDES);
        List<Consumer<TypedQuery<?>>> liaisons = new ArrayList<>();
        liaisons.add(requete -> requete.setParameter("locataire", locataire.valeur()));
        CriteresCommandes.Filtres filtres = criteres.filtres();
        filtres.site().ifPresent(site -> ajouter(jpql, liaisons, FILTRE_SITE, requete -> requete.setParameter("site", site.valeur())));
        filtres.fournisseur().ifPresent(fournisseur -> ajouter(jpql, liaisons, FILTRE_FOURNISSEUR,
                requete -> requete.setParameter("fournisseur", fournisseur.valeur())));
        filtres.etat().ifPresent(etat -> ajouter(jpql, liaisons, FILTRE_ETAT, requete -> requete.setParameter("etat", etat.name())));
        if (criteres.fournisseurRattache().isPresent()) {
            UUID rattache = criteres.fournisseurRattache().get().valeur();
            ajouter(jpql, liaisons, FILTRE_RATTACHE, requete -> requete.setParameter("rattache", rattache));
        } else {
            criteres.sites().ifPresent(sites -> ajouter(jpql, liaisons, FILTRE_SITES,
                    requete -> requete.setParameter("sites", sites.stream().map(SiteId::valeur).toList())));
        }
        return new Requete(jpql.toString(), liaisons);
    }

    private static void ajouter(StringBuilder jpql, List<Consumer<TypedQuery<?>>> liaisons, String clause, Consumer<TypedQuery<?>> liaison) {
        jpql.append(clause);
        liaisons.add(liaison);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CommandeDetailVue> commande(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return commandes.findByLocataireIdAndId(locataire.valeur(), commande.valeur()).map(ligne -> ApprovisionnementPersistanceMappeur
                .detail(ligne, lignes.findByLocataireIdAndCommandeIdOrderByDenreeNomAscDenreeIdAsc(locataire.valeur(), commande.valeur())));
    }
}
