package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql;

/**
 * Requêtes paramétrées du provisionnement SCIM, des groupes provisionnés et de la protection de l'administration (ADR 0111) ;
 * toujours exécutées dans la portée du tenant (RLS forcée).
 */
public final class ProvisionnementSql {

    public static final String JETON_CHARGER = "SELECT empreinte, emis_le FROM identite.jeton_scim WHERE locataire_id = :locataire";
    public static final String JETON_REMPLACER = "INSERT INTO identite.jeton_scim (locataire_id, empreinte, emis_le) "
            + "VALUES (:locataire, :empreinte, :emisLe) ON CONFLICT (locataire_id) "
            + "DO UPDATE SET empreinte = EXCLUDED.empreinte, emis_le = EXCLUDED.emis_le";
    public static final String JETON_RETIRER = "DELETE FROM identite.jeton_scim WHERE locataire_id = :locataire";

    public static final String COMPTE_AJOUTER = "INSERT INTO identite.compte_provisionne "
            + "(locataire_id, utilisateur_id, nom_utilisateur, identifiant_externe) VALUES (:locataire, :utilisateur, :nom, :externe)";
    public static final String COMPTE_RENOMMER = "UPDATE identite.compte_provisionne SET nom_utilisateur = :nom "
            + "WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur";
    public static final String COMPTE_CHARGER = "SELECT nom_utilisateur, identifiant_externe FROM identite.compte_provisionne "
            + "WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur";
    public static final String COMPTE_RETIRER = "DELETE FROM identite.compte_provisionne "
            + "WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur";
    public static final String COMPTES_PARMI = "SELECT utilisateur_id FROM identite.compte_provisionne "
            + "WHERE locataire_id = :locataire AND utilisateur_id IN (:utilisateurs)";

    public static final String GROUPE_AJOUTER = "INSERT INTO identite.groupe_provisionne (locataire_id, id, nom, identifiant_externe) "
            + "VALUES (:locataire, :id, :nom, :externe)";
    public static final String GROUPE_DECRIRE = "UPDATE identite.groupe_provisionne SET nom = :nom, identifiant_externe = :externe "
            + "WHERE locataire_id = :locataire AND id = :id";
    public static final String GROUPE_CHARGER = "SELECT nom, identifiant_externe FROM identite.groupe_provisionne "
            + "WHERE locataire_id = :locataire AND id = :id";
    public static final String GROUPE_RETIRER = "DELETE FROM identite.groupe_provisionne WHERE locataire_id = :locataire AND id = :id";
    public static final String MEMBRES = "SELECT utilisateur_id FROM identite.membre_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND groupe_id = :groupe ORDER BY utilisateur_id";
    public static final String MEMBRE_AJOUTER = "INSERT INTO identite.membre_groupe_provisionne (locataire_id, groupe_id, utilisateur_id) "
            + "VALUES (:locataire, :groupe, :utilisateur) ON CONFLICT DO NOTHING";
    public static final String MEMBRE_RETIRER = "DELETE FROM identite.membre_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND groupe_id = :groupe AND utilisateur_id = :utilisateur";
    public static final String MEMBRE_RETIRER_PARTOUT = "DELETE FROM identite.membre_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur";
    public static final String ROLES = "SELECT role_id FROM identite.role_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND groupe_id = :groupe ORDER BY role_id";
    public static final String ROLE_LIER = "INSERT INTO identite.role_groupe_provisionne (locataire_id, groupe_id, role_id) "
            + "VALUES (:locataire, :groupe, :role) ON CONFLICT DO NOTHING";
    public static final String ROLE_DELIER = "DELETE FROM identite.role_groupe_provisionne "
            + "WHERE locataire_id = :locataire AND groupe_id = :groupe AND role_id = :role";
    public static final String ROLES_DU_MEMBRE = "SELECT DISTINCT r.role_id FROM identite.role_groupe_provisionne r "
            + "JOIN identite.membre_groupe_provisionne m ON m.locataire_id = r.locataire_id AND m.groupe_id = r.groupe_id "
            + "WHERE m.locataire_id = :locataire AND m.utilisateur_id = :utilisateur";

    public static final String ATTRIBUTIONS_FEDERATION = "SELECT role_id FROM identite.attribution "
            + "WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur AND source = 'federation'";
    public static final String ATTRIBUTION_RETIRER = "DELETE FROM identite.attribution WHERE locataire_id = :locataire "
            + "AND utilisateur_id = :utilisateur AND role_id = :role AND source = 'federation'";
    /** Pour tout le tenant ; sans effet si le rôle est déjà attribué (à la main, par l'annuaire ou par la fédération). */
    public static final String ATTRIBUTION_AJOUTER = "INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id, source) "
            + "VALUES (:locataire, :id, :utilisateur, :role, 'federation') ON CONFLICT DO NOTHING";

    public static final String PROTECTION_CHARGER = "SELECT second_facteur_exige, preuve FROM identite.protection_administration "
            + "WHERE locataire_id = :locataire";
    public static final String PROTECTION_ENREGISTRER = "INSERT INTO identite.protection_administration "
            + "(locataire_id, second_facteur_exige, preuve) VALUES (:locataire, :exige, :preuve) ON CONFLICT (locataire_id) "
            + "DO UPDATE SET second_facteur_exige = EXCLUDED.second_facteur_exige, preuve = EXCLUDED.preuve";

    private static final String UTILISATEURS = "FROM identite.compte_provisionne c JOIN identite.utilisateur u "
            + "ON u.locataire_id = c.locataire_id AND u.id = c.utilisateur_id WHERE c.locataire_id = :locataire ";
    private static final String UTILISATEURS_FILTRE = UTILISATEURS
            + "AND (CAST(:nom AS VARCHAR) IS NULL OR lower(c.nom_utilisateur) = lower(CAST(:nom AS VARCHAR))) "
            + "AND (CAST(:externe AS VARCHAR) IS NULL OR c.identifiant_externe = CAST(:externe AS VARCHAR)) ";
    private static final String COLONNES_UTILISATEUR = "SELECT c.utilisateur_id, c.nom_utilisateur, u.nom_affiche, "
            + "c.identifiant_externe, u.est_actif ";
    public static final String UTILISATEUR = COLONNES_UTILISATEUR + UTILISATEURS + "AND c.utilisateur_id = :utilisateur";
    public static final String UTILISATEURS_PAGE = COLONNES_UTILISATEUR + UTILISATEURS_FILTRE
            + "ORDER BY c.nom_utilisateur, c.utilisateur_id LIMIT :limite OFFSET :decalage";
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
