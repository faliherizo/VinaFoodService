package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql;

/** Requêtes du module organisation ; paramètres nommés, toujours filtrées par tenant. */
public final class OrganisationSql {

    public static final String INSERTION_REGION = "INSERT INTO organisation.region (locataire_id, id, code, nom) "
            + "VALUES (:locataire, :id, :code, :nom)";
    public static final String REGION_EXISTE = "SELECT EXISTS (SELECT 1 FROM organisation.region "
            + "WHERE locataire_id = :locataire AND id = :id)";
    public static final String REGIONS = "SELECT id, code, nom FROM organisation.region WHERE locataire_id = :locataire "
            + "ORDER BY code LIMIT :limite";

    public static final String INSERTION_INSTALLATION = "INSERT INTO organisation.installation (locataire_id, id, code, "
            + "nom, active_du, active_au, type_installation_id, region_id, fuseau, capacite) VALUES (:locataire, :id, :code, :nom, "
            + ":activeDu, :activeAu, :type, :region, :fuseau, :capacite)";
    public static final String FERMETURE = "UPDATE organisation.installation SET active_au = :activeAu "
            + "WHERE locataire_id = :locataire AND id = :id";
    public static final String INSTALLATION = "SELECT id, locataire_id, code, nom, active_du, active_au, type_installation_id, "
            + "region_id, fuseau, capacite FROM organisation.installation WHERE locataire_id = :locataire AND id = :id";
    static final String VUE = "SELECT id, code, nom, active_du, active_au, type_installation_id, region_id, fuseau, capacite, "
            + "(active_du <= :jour AND (active_au IS NULL OR :jour < active_au)) AS est_active FROM organisation.installation "
            + "WHERE locataire_id = :locataire";
    public static final String LISTE = VUE + " ORDER BY code LIMIT :limite";
    public static final String VUE_PAR_IDENTIFIANT = VUE + " AND id = :id";

    public static final String INSERTION_LIEU_STOCKAGE = "INSERT INTO organisation.lieu_stockage (locataire_id, id, "
            + "installation_id, code, nom, type_lieu_id) VALUES (:locataire, :id, :installation, :code, :nom, :type)";
    public static final String LIEUX_STOCKAGE = "SELECT id, installation_id, code, nom, type_lieu_id FROM organisation.lieu_stockage "
            + "WHERE locataire_id = :locataire AND installation_id = :installation ORDER BY code LIMIT :limite";

    public static final String PARAMETRES = "SELECT catalogue_types_installation_id, catalogue_types_lieu_id "
            + "FROM organisation.parametre_organisation WHERE locataire_id = :locataire";
    public static final String ENREGISTREMENT_PARAMETRES = "INSERT INTO organisation.parametre_organisation (locataire_id, "
            + "catalogue_types_installation_id, catalogue_types_lieu_id) VALUES (:locataire, :site, :lieux) "
            + "ON CONFLICT (locataire_id) DO UPDATE SET catalogue_types_installation_id = EXCLUDED.catalogue_types_installation_id, "
            + "catalogue_types_lieu_id = EXCLUDED.catalogue_types_lieu_id, modifie_le = now()";

    private OrganisationSql() {
    }
}
