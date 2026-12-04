package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql;

/**
 * Recherches filtrées et paginées du provisionnement SCIM (ADR 0111), seules restées sur JdbcClient : les écritures passent par
 * Spring Data JPA (ADR 0009). Toujours exécutées dans la portée du tenant (RLS forcée). Le tri des comptes suit
 * {@code lower(nom_utilisateur)}, que sert l'index d'unicité du nom.
 */
public final class ProvisionnementSql {

    public static final String JETON_CHARGER = "SELECT empreinte, emis_le FROM identite.jeton_scim WHERE locataire_id = :locataire";

    public static final String GROUPE_CHARGER = "SELECT nom, identifiant_externe FROM identite.groupe_provisionne "
            + "WHERE locataire_id = :locataire AND id = :id";
    public static final String MEMBRES = "SELECT utilisateur_id FROM identite.membre_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND groupe_id = :groupe ORDER BY utilisateur_id";
    public static final String ROLES = "SELECT role_id FROM identite.role_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND groupe_id = :groupe ORDER BY role_id";

    public static final String PROTECTION_CHARGER = "SELECT second_facteur_exige, preuve FROM identite.protection_administration "
            + "WHERE locataire_id = :locataire";

    private static final String UTILISATEURS = "FROM identite.compte_provisionne c JOIN identite.utilisateur u "
            + "ON u.locataire_id = c.locataire_id AND u.id = c.utilisateur_id WHERE c.locataire_id = :locataire ";
    private static final String UTILISATEURS_FILTRE = UTILISATEURS
            + "AND (CAST(:nom AS VARCHAR) IS NULL OR lower(c.nom_utilisateur) = lower(CAST(:nom AS VARCHAR))) "
            + "AND (CAST(:externe AS VARCHAR) IS NULL OR c.identifiant_externe = CAST(:externe AS VARCHAR)) ";
    private static final String COLONNES_UTILISATEUR = "SELECT c.utilisateur_id, c.nom_utilisateur, u.nom_affiche, "
            + "c.identifiant_externe, u.est_actif ";
    public static final String UTILISATEUR = COLONNES_UTILISATEUR + UTILISATEURS + "AND c.utilisateur_id = :utilisateur";
    public static final String UTILISATEURS_PAGE = COLONNES_UTILISATEUR + UTILISATEURS_FILTRE
            + "ORDER BY lower(c.nom_utilisateur), c.utilisateur_id LIMIT :limite OFFSET :decalage";
    public static final String UTILISATEURS_TOTAL = "SELECT count(*) " + UTILISATEURS_FILTRE;

    private static final String GROUPES_FILTRE = "FROM identite.groupe_provisionne g WHERE g.locataire_id = :locataire "
            + "AND (CAST(:nom AS VARCHAR) IS NULL OR lower(g.nom) = lower(CAST(:nom AS VARCHAR))) "
            + "AND (CAST(:externe AS VARCHAR) IS NULL OR g.identifiant_externe = CAST(:externe AS VARCHAR)) ";
    public static final String GROUPES_PAGE = "SELECT g.id, g.nom, g.identifiant_externe, "
            + "(SELECT count(*) FROM identite.membre_groupe_provisionne m WHERE m.locataire_id = g.locataire_id "
            + "AND m.groupe_id = g.id) AS membres " + GROUPES_FILTRE + "ORDER BY lower(g.nom), g.id LIMIT :limite OFFSET :decalage";
    public static final String GROUPES_TOTAL = "SELECT count(*) " + GROUPES_FILTRE;

    private ProvisionnementSql() {
    }
}
