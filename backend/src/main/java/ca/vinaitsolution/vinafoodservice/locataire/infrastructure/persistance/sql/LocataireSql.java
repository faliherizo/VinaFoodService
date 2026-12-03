package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql;

/**
 * Requêtes du registre {@code locataire.locataire}. Console plateforme : portée plateforme posée par l'adaptateur (ADR 0011) ;
 * contrôle du tenant actif : portée du tenant (la RLS ne lui montre que sa ligne).
 */
public final class LocataireSql {

    static final String COLONNES = "locataire_id, code, nom, langues_actives, fuseau_horaire, administrateur_initial, "
            + "motif_suspension";
    public static final String INSERTION = "INSERT INTO locataire.locataire (" + COLONNES + ") VALUES (:id, :code, :nom, "
            + ":langues, :fuseau, :administrateur, :motif)";
    public static final String MISE_A_JOUR_SUSPENSION = "UPDATE locataire.locataire SET motif_suspension = :motif, "
            + "modifie_le = now() WHERE locataire_id = :id";
    public static final String PAR_IDENTIFIANT = "SELECT " + COLONNES + " FROM locataire.locataire WHERE locataire_id = :id";
    public static final String LISTE = "SELECT " + COLONNES + " FROM locataire.locataire ORDER BY code "
            + "LIMIT :limite OFFSET :decalage";
    public static final String NOMBRE = "SELECT count(*) FROM locataire.locataire";
    /** Connexion locale (VM-02) : tenant actif d'un code, en portée plateforme ; code d'un tenant, dans sa propre portée. */
    public static final String ACTIF_PAR_CODE = "SELECT locataire_id FROM locataire.locataire WHERE code = :code "
            + "AND motif_suspension IS NULL";
    public static final String CODE = "SELECT code FROM locataire.locataire WHERE locataire_id = :id";
    public static final String ACTIFS = "SELECT locataire_id::text FROM locataire.locataire WHERE motif_suspension IS NULL "
            + "ORDER BY locataire_id LIMIT :taille OFFSET :decalage";
    public static final String NOMBRE_ACTIFS = "SELECT count(*) FROM locataire.locataire WHERE motif_suspension IS NULL";
    /** Demande et attestation de destruction (MT-09 b) : absente si aucune demande. */
    public static final String DESTRUCTION = "SELECT CAST(destruction AS text) FROM locataire.locataire WHERE locataire_id = :id "
            + "AND destruction IS NOT NULL";
    public static final String ENREGISTRER_DESTRUCTION = "UPDATE locataire.locataire SET destruction = CAST(:destruction AS jsonb), "
            + "modifie_le = now() WHERE locataire_id = :id";
    /** Modules désactivés (MT-10 a), en liste séparée par des virgules (codes en minuscules seulement). */
    public static final String MODULES_INACTIFS = "SELECT array_to_string(modules_inactifs, ',') FROM locataire.locataire "
            + "WHERE locataire_id = :id";
    public static final String ENREGISTRER_MODULES_INACTIFS = "UPDATE locataire.locataire SET modules_inactifs = "
            + "string_to_array(:inactifs, ','), offre_id = CAST(:offre AS uuid), modifie_le = now() WHERE locataire_id = :id";
    /** Accès fonctionnel (MT-10 a, MT-10 b) : modules désactivés et offre souscrite. */
    public static final String ACCES_FONCTIONNEL = "SELECT array_to_string(modules_inactifs, ',') AS inactifs, offre_id::text AS offre "
            + "FROM locataire.locataire WHERE locataire_id = :id";
    /** Plafond de licences de l'offre du tenant (MT-10 b), lu dans sa portée ; absent sans offre ou sans plafond. */
    public static final String PLAFOND_LICENCES = "SELECT o.plafond_licences FROM locataire.locataire l "
            + "JOIN plateforme.offre o ON o.offre_id = l.offre_id WHERE l.locataire_id = :id AND o.plafond_licences IS NOT NULL";
    public static final String EST_ACTIF = "SELECT motif_suspension IS NULL FROM locataire.locataire WHERE locataire_id = :id";

    public static final String EST_ADMINISTRATEUR_INITIAL = "SELECT administrateur_initial = :sujet FROM locataire.locataire "
            + "WHERE locataire_id = :id";

    public static final String FOURNISSEUR = "SELECT CAST(fournisseur_identite AS text) FROM locataire.locataire "
            + "WHERE locataire_id = :id AND fournisseur_identite IS NOT NULL";

    public static final String ENREGISTRER_FOURNISSEUR = "UPDATE locataire.locataire SET fournisseur_identite = "
            + "CAST(:fournisseur AS jsonb), modifie_le = now() WHERE locataire_id = :id";

    public static final String FOURNISSEUR_PAR_EMETTEUR = "SELECT locataire_id, CAST(fournisseur_identite AS text) AS fournisseur "
            + "FROM locataire.locataire WHERE fournisseur_identite ->> 'emetteur' = :emetteur "
            + "AND CAST(fournisseur_identite ->> 'estActif' AS boolean)";

    /** Liste publique (MT-12 b) : organisations actives, à fournisseur actif, rendues visibles par l'éditeur ; code et nom seulement. */
    public static final String ORGANISATIONS_VISIBLES = "SELECT code, nom FROM locataire.locataire WHERE motif_suspension IS NULL "
            + "AND CAST(fournisseur_identite ->> 'estActif' AS boolean) "
            + "AND COALESCE(CAST(fournisseur_identite ->> 'estVisibleAuChoix' AS boolean), false) ORDER BY nom, code LIMIT :limite";

    public static final String ORGANISATION_PAR_CODE = "SELECT code, nom, CAST(fournisseur_identite AS text) AS fournisseur "
            + "FROM locataire.locataire WHERE code = :code AND motif_suspension IS NULL "
            + "AND CAST(fournisseur_identite ->> 'estActif' AS boolean)";

    private LocataireSql() {
    }
}
