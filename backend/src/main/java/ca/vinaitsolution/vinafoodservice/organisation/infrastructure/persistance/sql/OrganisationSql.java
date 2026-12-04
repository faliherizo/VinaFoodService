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
            + "nom, active_du, active_au, type_installation_id, region_id, fuseau, capacite, version, modifie_par, modifie_le) "
            + "VALUES (:locataire, :id, :code, :nom, :activeDu, :activeAu, :type, :region, :fuseau, :capacite, :version, :auteur, :le)";
    /**
     * Écriture conditionnelle (verrou optimiste, ADR 0040) : 0 ligne si une autre écriture a changé la version lue. Le code et
     * le type ne sont jamais réécrits.
     */
    public static final String MISE_A_JOUR_INSTALLATION = "UPDATE organisation.installation SET nom = :nom, region_id = :region, "
            + "fuseau = :fuseau, capacite = :capacite, active_au = :activeAu, version = :version, modifie_par = :auteur, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";
    /** Un site antérieur au suivi des versions (VF-01d) n'a pas d'auteur ; son instant est celui de la migration. */
    public static final String INSTALLATION = "SELECT id, locataire_id, code, nom, active_du, active_au, type_installation_id, "
            + "region_id, fuseau, capacite, version, modifie_par, modifie_le FROM organisation.installation "
            + "WHERE locataire_id = :locataire AND id = :id";
    static final String VUE = "SELECT id, code, nom, active_du, active_au, type_installation_id, region_id, fuseau, capacite, "
            + "version, (active_du <= :jour AND (active_au IS NULL OR :jour < active_au)) AS est_active FROM organisation.installation "
            + "WHERE locataire_id = :locataire";
    public static final String LISTE = VUE + " ORDER BY code LIMIT :limite";
    /** Sites actifs au jour donné (VF-32) : même période d'activité que la vue, fin exclue. */
    public static final String NOMBRE_SITES_ACTIFS = "SELECT count(*) FROM organisation.installation WHERE locataire_id = :locataire "
            + "AND active_du <= :jour AND (active_au IS NULL OR :jour < active_au)";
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
