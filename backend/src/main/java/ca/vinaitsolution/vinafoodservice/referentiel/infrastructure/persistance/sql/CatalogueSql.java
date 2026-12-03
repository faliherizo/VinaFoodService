package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql;

/**
 * Requêtes des tables {@code referentiel.catalogue}, {@code valeur_catalogue} et {@code correspondance_code} ; paramètres
 * nommés seulement, toujours filtrées par tenant. Un filtre de date facultatif passe par {@code CAST(:date AS date) IS NULL}.
 */
public final class CatalogueSql {

    public static final String INSERTION_CATALOGUE = "INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles, "
            + "version, modifie_par, modifie_le) VALUES (:locataire, :id, :code, CAST(:libelles AS jsonb), :version, :auteur, :le)";
    /** Un catalogue antérieur au suivi des versions (VM-03) n'a pas d'auteur ; son instant est celui de sa création. */
    static final String COLONNES_CATALOGUE = "SELECT locataire_id, id, code, libelles, version, modifie_par, "
            + "COALESCE(modifie_le, cree_le) AS modifie_le FROM referentiel.catalogue WHERE locataire_id = :locataire";
    public static final String CATALOGUE = COLONNES_CATALOGUE + " AND id = :id";
    /**
     * Écriture conditionnelle (verrou optimiste, ADR 0040) : 0 ligne si une autre écriture a changé la version lue. Le code n'est
     * jamais réécrit : le rôle applicatif n'a le droit de modifier que les libellés et la révision.
     */
    public static final String MISE_A_JOUR_CATALOGUE = "UPDATE referentiel.catalogue SET libelles = CAST(:libelles AS jsonb), "
            + "version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";
    public static final String CATALOGUES = COLONNES_CATALOGUE + " ORDER BY code LIMIT :limite";

    public static final String INSERTION_VALEUR = "INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, "
            + "code, libelles, ordre, effet_du, effet_au, est_suspendue) VALUES (:locataire, :id, :catalogue, :code, "
            + "CAST(:libelles AS jsonb), :ordre, :effetDu, :effetAu, :estSuspendue)";
    public static final String MISE_A_JOUR_VALEUR = "UPDATE referentiel.valeur_catalogue SET libelles = CAST(:libelles AS jsonb), "
            + "ordre = :ordre, effet_au = :effetAu, est_suspendue = :estSuspendue WHERE locataire_id = :locataire AND id = :id";
    public static final String VALEUR = "SELECT locataire_id, id, catalogue_id, code, libelles, ordre, effet_du, effet_au, "
            + "est_suspendue FROM referentiel.valeur_catalogue WHERE locataire_id = :locataire AND id = :id";

    /** « En vigueur » = proposée aujourd'hui : dans sa période d'effet et non suspendue (MT-04 bis, règle 5). */
    static final String VUE_VALEUR = "SELECT v.id, v.catalogue_id, v.code, v.libelles, v.ordre, v.effet_du, v.effet_au, "
            + "v.est_suspendue, (v.effet_du <= :jour AND (v.effet_au IS NULL OR :jour < v.effet_au) AND NOT v.est_suspendue) "
            + "AS est_en_vigueur FROM referentiel.valeur_catalogue v ";
    static final String FILTRE_VALEURS = "WHERE v.locataire_id = :locataire AND v.catalogue_id = :catalogue "
            + "AND (CAST(:date AS date) IS NULL OR (v.effet_du <= :date AND (v.effet_au IS NULL OR :date < v.effet_au)))";
    public static final String VALEURS = VUE_VALEUR + FILTRE_VALEURS
            + " ORDER BY v.ordre, v.code LIMIT :limite OFFSET :decalage";
    public static final String NOMBRE_VALEURS = "SELECT count(*) FROM referentiel.valeur_catalogue v " + FILTRE_VALEURS;
    public static final String VALEURS_BORNEES = VUE_VALEUR
            + "WHERE v.locataire_id = :locataire AND v.catalogue_id = :catalogue ORDER BY v.ordre, v.code LIMIT :limite";

    public static final String INSERTION_CORRESPONDANCE = "INSERT INTO referentiel.correspondance_code (locataire_id, id, "
            + "catalogue_id, systeme_source, code_source, valeur_catalogue_id, effet_du, effet_au) VALUES (:locataire, :id, "
            + ":catalogue, :systeme, :code, :valeur, :effetDu, :effetAu)";
    /** Ne ferme qu'une correspondance encore ouverte : 0 ligne signifie qu'un autre administrateur l'a déjà remplacée. */
    public static final String FERMETURE_CORRESPONDANCE = "UPDATE referentiel.correspondance_code SET effet_au = :effetAu "
            + "WHERE locataire_id = :locataire AND id = :id AND effet_au IS NULL";
    public static final String CORRESPONDANCE = "SELECT locataire_id, id, catalogue_id, systeme_source, code_source, "
            + "valeur_catalogue_id, effet_du, effet_au FROM referentiel.correspondance_code "
            + "WHERE locataire_id = :locataire AND id = :id";
    static final String FILTRE_CORRESPONDANCES = "WHERE c.locataire_id = :locataire AND c.catalogue_id = :catalogue "
            + "AND (CAST(:date AS date) IS NULL OR (c.effet_du <= :date AND (c.effet_au IS NULL OR :date < c.effet_au)))";
    public static final String CORRESPONDANCES = "SELECT c.id, c.catalogue_id, c.systeme_source, c.code_source, "
            + "c.valeur_catalogue_id, v.code AS code_valeur, c.effet_du, c.effet_au, "
            + "(c.effet_du <= :jour AND (c.effet_au IS NULL OR :jour < c.effet_au)) AS est_en_vigueur "
            + "FROM referentiel.correspondance_code c JOIN referentiel.valeur_catalogue v "
            + "ON v.locataire_id = c.locataire_id AND v.id = c.valeur_catalogue_id " + FILTRE_CORRESPONDANCES
            + " ORDER BY c.systeme_source, c.code_source, c.effet_du DESC LIMIT :limite OFFSET :decalage";
    public static final String NOMBRE_CORRESPONDANCES = "SELECT count(*) FROM referentiel.correspondance_code c "
            + FILTRE_CORRESPONDANCES;
    public static final String RESOLUTION = VUE_VALEUR + "JOIN referentiel.correspondance_code c "
            + "ON c.locataire_id = v.locataire_id AND c.valeur_catalogue_id = v.id "
            + "JOIN referentiel.catalogue k ON k.locataire_id = c.locataire_id AND k.id = c.catalogue_id "
            + "WHERE c.locataire_id = :locataire AND k.code = :catalogue AND c.systeme_source = :systeme "
            + "AND c.code_source = :codeSource AND c.effet_du <= :jour AND (c.effet_au IS NULL OR :jour < c.effet_au)";

    private CatalogueSql() {
    }
}
