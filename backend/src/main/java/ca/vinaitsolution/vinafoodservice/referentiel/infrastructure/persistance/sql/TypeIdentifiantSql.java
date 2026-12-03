package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql;

/** Requêtes de la table {@code referentiel.type_identifiant} ; paramètres nommés seulement, toujours filtrées par tenant. */
public final class TypeIdentifiantSql {

    static final String COLONNES = "id, locataire_id, code, libelles, portee, algorithme_validation, "
            + "parametre_validation, sensibilite, caracteres_visibles, est_unique, exige_motif_demasquage, est_actif, "
            + "justification_activation";

    public static final String INSERTION = "INSERT INTO referentiel.type_identifiant (" + COLONNES + ") VALUES "
            + "(:id, :locataire, :code, CAST(:libelles AS jsonb), :portee, :algorithme, :parametre, :sensibilite, "
            + ":visibles, :unique, :motif, :actif, :justification)";

    public static final String MISE_A_JOUR_ACTIVATION = "UPDATE referentiel.type_identifiant "
            + "SET est_actif = :actif, justification_activation = :justification "
            + "WHERE locataire_id = :locataire AND id = :id";

    public static final String PAR_IDENTIFIANT = "SELECT " + COLONNES + " FROM referentiel.type_identifiant "
            + "WHERE locataire_id = :locataire AND id = :id";

    public static final String PAR_CODE = "SELECT " + COLONNES + " FROM referentiel.type_identifiant "
            + "WHERE locataire_id = :locataire AND code = :code";

    public static final String LISTE = "SELECT " + COLONNES + " FROM referentiel.type_identifiant "
            + "WHERE locataire_id = :locataire AND (est_actif OR NOT :actifsSeulement) ORDER BY code LIMIT :limite";

    private TypeIdentifiantSql() {
    }
}
