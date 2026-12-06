package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql;

/** Requêtes natives et JPQL paramétrées du module approvisionnement (aucune concaténation de valeur). */
public final class ApprovisionnementSql {

    public static final String INSERTION_COMMANDE = "INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, "
            + "fournisseur_id, periode_du, periode_au, livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le) "
            + "VALUES (:locataire, :id, :numero, :site, :fournisseur, :du, :au, :livraison, :etat, :version, :par, :le, :par, :le)";

    public static final String INSERTION_LIGNE = "INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, "
            + "denree_nom, unite_id, article_id, code_produit, format, facteur, besoin_menus, stock, en_attente, proposee, commandee, prix) "
            + "VALUES (:locataire, :commande, :denree, :nom, :unite, :article, :code, :format, :facteur, :menus, :stock, :attente, "
            + ":proposee, :commandee, :prix)";

    /** Suivi d'une commande sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_COMMANDE = "UPDATE approvisionnement.commande SET etat = :etat, version = :version, "
            + "modifie_par = :par, modifie_le = :le, soumis_par = :soumisPar, soumis_le = :soumisLe, decide_par = :decidePar, "
            + "decide_le = :decideLe, commentaire_retour = :commentaire, envoyee_le = :envoyeeLe "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Quantité commandée d'une ligne dont la valeur a changé (le déclencheur refuse toute ligne d'une commande non brouillon). */
    public static final String MISE_A_JOUR_LIGNE = "UPDATE approvisionnement.ligne_commande SET commandee = :commandee "
            + "WHERE locataire_id = :locataire AND commande_id = :commande AND denree_id = :denree AND commandee <> :commandee";

    /** Réserve le rang suivant de l'année, sous le verrou de la ligne du compteur (appels simultanés sérialisés). */
    public static final String PROCHAIN_NUMERO = "INSERT INTO approvisionnement.compteur_commande AS c (locataire_id, annee, dernier) "
            + "VALUES (:locataire, :annee, 1) ON CONFLICT (locataire_id, annee) DO UPDATE SET dernier = c.dernier + 1 RETURNING c.dernier";

    public static final String INSERTION_CANAL = "INSERT INTO approvisionnement.canal_fournisseur (locataire_id, fournisseur_id, courriel, "
            + "version, modifie_par, modifie_le) VALUES (:locataire, :fournisseur, :courriel, :version, :par, :le) "
            + "ON CONFLICT (locataire_id, fournisseur_id) DO NOTHING";

    public static final String MISE_A_JOUR_CANAL = "UPDATE approvisionnement.canal_fournisseur SET courriel = :courriel, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND fournisseur_id = :fournisseur AND version = :versionLue";

    /** Nombre de lignes et montant (somme des lignes arrondies au cent) des commandes d'une page. */
    public static final String BILANS = "SELECT commande_id, count(*), coalesce(sum(round(commandee * prix, 2)), 0) "
            + "FROM approvisionnement.ligne_commande WHERE locataire_id = :locataire AND commande_id IN (:commandes) GROUP BY commande_id";

    /**
     * Quantités en attente, en unité principale : commandes envoyées du site livrées entre aujourd'hui et la fin de la période
     * (ADR 0122), quantité commandée × facteur de l'article ; une commande dont la réception est attestée est soldée (VF-10, ADR 0130).
     */
    public static final String EN_ATTENTE = "SELECT l.denree_id, sum(l.commandee * l.facteur) FROM approvisionnement.ligne_commande l "
            + "JOIN approvisionnement.commande c ON c.locataire_id = l.locataire_id AND c.id = l.commande_id "
            + "WHERE c.locataire_id = :locataire AND c.site_id = :site AND c.etat = 'ENVOYEE' AND c.livraison_le BETWEEN :du AND :au "
            + "AND l.denree_id IN (:denrees) AND NOT EXISTS (SELECT 1 FROM approvisionnement.reception r "
            + "WHERE r.locataire_id = c.locataire_id AND r.commande_id = c.id AND r.etat = 'ATTESTEE') GROUP BY l.denree_id";

    /** Liste des commandes : clauses fixes ajoutées selon les filtres présents, paramètres liés. */
    public static final String COMMANDES = "FROM CommandeJpa c WHERE c.locataireId = :locataire";
    public static final String FILTRE_SITE = " AND c.siteId = :site";
    public static final String FILTRE_SITES = " AND c.siteId IN :sites";
    public static final String FILTRE_FOURNISSEUR = " AND c.fournisseurId = :fournisseur";
    public static final String FILTRE_ETAT = " AND c.etat = :etat";
    public static final String FILTRE_RATTACHE = " AND c.fournisseurId = :rattache AND c.etat = 'ENVOYEE'";
    public static final String ORDRE = " ORDER BY c.prepareLe DESC, c.id ASC";

    private ApprovisionnementSql() {
    }
}
