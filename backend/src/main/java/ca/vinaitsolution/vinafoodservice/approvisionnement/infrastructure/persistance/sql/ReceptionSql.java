package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql;

/** Requêtes natives paramétrées des réceptions (VF-10, ADR 0130) : aucune concaténation de valeur. */
public final class ReceptionSql {

    public static final String INSERTION_RECEPTION = "INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, "
            + "bon_livraison, livree_le, etat, version, commencee_par, commencee_le, modifie_par, modifie_le) "
            + "VALUES (:locataire, :id, :commande, :bon, :livreLe, :etat, :version, :par, :le, :par, :le)";

    /** En-tête de la réception d'une commande, avec le numéro, le site et le fournisseur de la commande. */
    public static final String RECEPTION = "SELECT r.id, r.bon_livraison, r.livree_le, r.etat, r.version, r.commencee_par, "
            + "r.commencee_le, r.modifie_par, r.modifie_le, r.attestee_par, r.attestee_le, c.numero, c.site_id, c.fournisseur_id "
            + "FROM approvisionnement.reception r JOIN approvisionnement.commande c ON c.locataire_id = r.locataire_id "
            + "AND c.id = r.commande_id WHERE r.locataire_id = :locataire AND r.commande_id = :commande";

    /** Articles attendus : lignes commandées (quantité non nulle), par nom. */
    public static final String ARTICLES = "SELECT denree_id, denree_nom, unite_id, facteur, commandee, prix "
            + "FROM approvisionnement.ligne_commande WHERE locataire_id = :locataire AND commande_id = :commande AND commandee > 0 "
            + "ORDER BY denree_nom, denree_id";

    /** Dernier constat de chaque denrée (rang le plus élevé). */
    public static final String DERNIERS_CONSTATS = "SELECT DISTINCT ON (denree_id) denree_id, quantite_livree, quantite_retournee, "
            + "motif_retour_id, substitution, prix_substitution, substitution_acceptee, peremption_le, saisi_par, saisi_le, "
            + "numero_lot FROM approvisionnement.constat_reception WHERE locataire_id = :locataire AND reception_id = :reception "
            + "ORDER BY denree_id, rang DESC";

    /** Suivi de la réception sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_RECEPTION = "UPDATE approvisionnement.reception SET etat = :etat, version = :version, "
            + "modifie_par = :par, modifie_le = :le, attestee_par = :attesteePar, attestee_le = :attesteeLe "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Ajoute un constat au rang suivant de sa denrée (journal en ajout seul). */
    public static final String INSERTION_CONSTAT = "INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, "
            + "denree_id, rang, quantite_livree, quantite_retournee, motif_retour_id, substitution, prix_substitution, "
            + "substitution_acceptee, peremption_le, numero_lot, saisi_par, saisi_le) SELECT :locataire, :reception, :denree, "
            + "coalesce(max(rang), 0) + 1, :livree, :retournee, :motif, :substitution, :prixSubstitution, :acceptee, :peremption, :lot, "
            + ":par, :le FROM approvisionnement.constat_reception WHERE locataire_id = :locataire AND reception_id = :reception "
            + "AND denree_id = :denree";

    public static final String INSERTION_DEMANDE = "INSERT INTO approvisionnement.demande_remboursement (locataire_id, id, "
            + "reception_id, numero, montant, emise_par, emise_le) VALUES (:locataire, :id, :reception, :numero, :montant, :par, :le)";

    public static final String INSERTION_RETOUR = "INSERT INTO approvisionnement.retour (locataire_id, demande_id, denree_id, "
            + "denree_nom, motif_retour_id, quantite, prix, montant) VALUES (:locataire, :demande, :denree, :nom, :motif, :quantite, "
            + ":prix, :montant)";

    public static final String DEMANDE = "SELECT id, numero, montant, emise_le FROM approvisionnement.demande_remboursement "
            + "WHERE locataire_id = :locataire AND reception_id = :reception";

    public static final String RETOURS = "SELECT denree_id, denree_nom, motif_retour_id, quantite, prix FROM approvisionnement.retour "
            + "WHERE locataire_id = :locataire AND demande_id = :demande ORDER BY denree_nom, denree_id";

    public static final String ETATS = "SELECT commande_id, etat FROM approvisionnement.reception "
            + "WHERE locataire_id = :locataire AND commande_id IN (:commandes)";

    private ReceptionSql() {
    }
}
