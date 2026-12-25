package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LivraisonsRecues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.CommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.LigneCommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.AvenantCommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneAvenantJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneCommandeJpa;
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
import java.util.stream.Collectors;

/**
 * Projections des commandes (ADR 0003) en HQL (ADR 0189) : page filtrée par les critères (clauses fixes, paramètres liés), bilans des
 * commandes de la page en une requête, réceptions attestées de la page en une autre (statut affiché, VF-92) ; détail, lignes et
 * historique des avenants lus sans l'agrégat.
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
    private static final String FILTRE_ETATS = " and c.etat in (:etats)";
    /** Un fournisseur rattaché ne lit que les commandes émises (envoyées, confirmées, annulées après l'envoi ; VF-92). */
    private static final String FILTRE_RATTACHE = " and c.fournisseurId = :rattache and c.envoyeeLe is not null";
    /** Réceptions attestées d'une commande de la page : au moins une solde la commande, au moins une laisse un reliquat (VF-91). */
    private static final String LIVRAISONS = """
            select r.commandeId, max(case when r.reliquat <> 'ATTENDU' then 1 else 0 end), max(case when r.reliquat = 'ATTENDU' then 1 else 0 end)
            from ReceptionJpa r where r.locataireId = :locataire and r.commandeId in (:commandes) and r.etat = 'ATTESTEE'
            group by r.commandeId
            """;
    private static final String ATTESTEE = "exists (select r.id from ReceptionJpa r where r.locataireId = c.locataireId and r.commandeId = c.id"
            + " and r.etat = 'ATTESTEE'";
    private static final String SOLDEE = ATTESTEE + " and r.reliquat <> 'ATTENDU')";
    private static final String PARTIELLE = ATTESTEE + " and r.reliquat = 'ATTENDU')";
    private static final String EMISE = " and c.etat in ('ENVOYEE', 'CONFIRMEE')";
    private static final String SANS_ECHEC = "c.echecCourrielLe is null and c.echecApiLe is null";
    /** Historique des avenants d'une commande, du plus récent au plus ancien, et leurs lignes. */
    private static final String AVENANTS = """
            select a from AvenantCommandeJpa a where a.locataireId = :locataire and a.commandeId = :commande order by a.numero desc
            """;
    private static final String LIGNES_AVENANTS = """
            select l from LigneAvenantJpa l where l.locataireId = :locataire and l.avenantId in (:avenants) order by l.denreeId
            """;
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

    /**
     * Clause HQL fixe du statut affiché, réplique de {@link StatutCommandeFournisseur#de} (VF-92) : reçue si une réception attestée
     * solde la commande, reçue partiellement si une réception attestée laisse un reliquat (et aucune ne la solde), puis l'état
     * enregistré et l'échec d'envoi d'une commande dont aucune réception n'est attestée.
     */
    static String clauseStatut(StatutCommandeFournisseur statut) {
        return switch (statut) {
            case BROUILLON -> " and c.etat = 'BROUILLON'";
            case A_VALIDER -> " and c.etat = 'A_VALIDER'";
            case ANNULEE -> " and c.etat = 'ANNULEE'";
            case RECUE -> EMISE + " and " + SOLDEE;
            case RECUE_PARTIELLEMENT -> EMISE + " and " + PARTIELLE + " and not " + SOLDEE;
            case CONFIRMEE -> " and c.etat = 'CONFIRMEE' and not " + ATTESTEE + ")";
            case ENVOI_EN_ECHEC -> " and c.etat = 'ENVOYEE' and not (" + SANS_ECHEC + ") and not " + ATTESTEE + ")";
            case ENVOYEE -> " and c.etat = 'ENVOYEE' and " + SANS_ECHEC + " and not " + ATTESTEE + ")";
        };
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
        Map<UUID, LivraisonsRecues> livraisons = livraisons(locataire, page.stream().map(CommandeJpa::id).toList());
        return new Page<>(page.stream().map(ligne -> vue(ligne, bilans.getOrDefault(ligne.id(), SANS_LIGNE),
                livraisons.getOrDefault(ligne.id(), LivraisonsRecues.AUCUNE))).toList(), pagination.page(), pagination.taille(), total);
    }

    private static CommandeVue vue(CommandeJpa ligne, Object[] bilan, LivraisonsRecues livraisons) {
        return ApprovisionnementPersistanceMappeur.vue(ligne, new ApprovisionnementPersistanceMappeur.Bilan(((Number) bilan[1]).intValue(),
                ((BigDecimal) bilan[2]).setScale(2), livraisons));
    }

    /** Réceptions attestées des commandes données (VF-91, VF-92) : reçue, partielle ; absentes sans réception attestée. */
    private Map<UUID, LivraisonsRecues> livraisons(LocataireId locataire, List<UUID> commandes) {
        Map<UUID, LivraisonsRecues> livraisons = new HashMap<>();
        if (commandes.isEmpty()) {
            return livraisons;
        }
        for (Object[] colonnes : entites.createQuery(LIVRAISONS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", commandes).getResultList()) {
            livraisons.put((UUID) colonnes[0], new LivraisonsRecues(((Number) colonnes[1]).intValue() > 0,
                    ((Number) colonnes[2]).intValue() > 0));
        }
        return livraisons;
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
        if (!filtres.etats().isEmpty()) {
            List<String> etats = filtres.etats().stream().map(Enum::name).sorted().toList();
            ajouter(jpql, liaisons, FILTRE_ETATS, requete -> requete.setParameter("etats", etats));
        }
        filtres.statut().ifPresent(statut -> jpql.append(clauseStatut(statut)));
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
        return commandes.findByLocataireIdAndId(locataire.valeur(), commande.valeur()).map(ligne -> {
            List<LigneCommandeJpa> contenu = lignes.findByLocataireIdAndCommandeIdOrderByDenreeNomAscDenreeIdAsc(locataire.valeur(),
                    commande.valeur());
            CommandeDetailVue detail = ApprovisionnementPersistanceMappeur.detail(ligne, contenu,
                    livraisons(locataire, List.of(ligne.id())).getOrDefault(ligne.id(), LivraisonsRecues.AUCUNE));
            return detail.avecHistorique(avenants(locataire, ligne.id(), contenu));
        });
    }

    /** Historique des avenants (≤ 99, du plus récent au plus ancien) et leurs lignes changées (≤ 500 chacun), en deux requêtes. */
    private List<CommandeDetailVue.AvenantVue> avenants(LocataireId locataire, UUID commande, List<LigneCommandeJpa> contenu) {
        List<AvenantCommandeJpa> avenants = entites.createQuery(AVENANTS, AvenantCommandeJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("commande", commande).getResultList();
        if (avenants.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<LigneAvenantJpa>> changements = entites.createQuery(LIGNES_AVENANTS, LigneAvenantJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("avenants", avenants.stream().map(AvenantCommandeJpa::id).toList())
                .getResultList().stream().collect(Collectors.groupingBy(LigneAvenantJpa::avenantId));
        Map<UUID, String> noms = contenu.stream().collect(Collectors.toMap(LigneCommandeJpa::denreeId, LigneCommandeJpa::denreeNom));
        return avenants.stream().map(avenant -> ApprovisionnementPersistanceMappeur.avenant(avenant,
                changements.getOrDefault(avenant.id(), List.of()), noms)).toList();
    }
}
