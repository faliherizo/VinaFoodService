package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql;

/** Requêtes du module organisation ; paramètres nommés, toujours filtrées par tenant. */
public final class OrganisationSql {

    public static final String INSERTION_INSTALLATION = "INSERT INTO organisation.installation (locataire_id, id, code, "
            + "nom, active_du, active_au, type_installation_id) VALUES (:locataire, :id, :code, :nom, :activeDu, :activeAu, :type)";
    public static final String FERMETURE = "UPDATE organisation.installation SET active_au = :activeAu "
            + "WHERE locataire_id = :locataire AND id = :id";
    public static final String INSTALLATION = "SELECT id, locataire_id, code, nom, active_du, active_au, "
            + "type_installation_id FROM organisation.installation WHERE locataire_id = :locataire AND id = :id";
    static final String VUE = "SELECT id, code, nom, active_du, active_au, type_installation_id, "
            + "(active_du <= :jour AND (active_au IS NULL OR :jour < active_au)) AS est_active FROM organisation.installation "
            + "WHERE locataire_id = :locataire";
    public static final String LISTE = VUE + " ORDER BY code LIMIT :limite";
    public static final String VUE_PAR_IDENTIFIANT = VUE + " AND id = :id";
    public static final String INSERTION_UNITE = "INSERT INTO organisation.unite (locataire_id, id, installation_id, code, "
            + "nom) VALUES (:locataire, :id, :installation, :code, :nom)";
    public static final String UNITES = "SELECT id, installation_id, code, nom FROM organisation.unite "
            + "WHERE locataire_id = :locataire AND installation_id = :installation ORDER BY code LIMIT :limite";

    public static final String PARAMETRES = "SELECT catalogue_types_installation_id FROM organisation.parametre_organisation "
            + "WHERE locataire_id = :locataire";
    public static final String ENREGISTREMENT_PARAMETRES = "INSERT INTO organisation.parametre_organisation (locataire_id, "
            + "catalogue_types_installation_id) VALUES (:locataire, :catalogue) ON CONFLICT (locataire_id) "
            + "DO UPDATE SET catalogue_types_installation_id = EXCLUDED.catalogue_types_installation_id, modifie_le = now()";

    private OrganisationSql() {
    }
}
