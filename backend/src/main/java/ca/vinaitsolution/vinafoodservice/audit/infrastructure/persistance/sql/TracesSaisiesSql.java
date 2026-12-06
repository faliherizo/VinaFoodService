package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql;

/**
 * Journal des saisies (EF-62, ADR 0156), en ajout seul. Fragments fixes assemblés selon les filtres présents ; toute valeur passe en
 * paramètre nommé, jamais dans le texte.
 */
public final class TracesSaisiesSql {

    public static final String INSERTION = "INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, "
            + "contenu, auteur, saisie_le) VALUES (:locataire, :id, :nature, :objet, :site, :jour, :valeur, CAST(:contenu AS jsonb), "
            + ":auteur, :le)";
    public static final String COLONNES = "SELECT id, nature, objet, site_id, jour, valeur, contenu::text AS contenu, auteur, saisie_le";
    public static final String COMPTER = "SELECT count(*)";
    public static final String SOURCE = " FROM audit.trace_saisie WHERE locataire_id = :locataire";
    public static final String NATURE = " AND nature = :nature";
    public static final String SITE = " AND site_id = :site";
    public static final String OBJET = " AND objet = :objet";
    public static final String DEPUIS = " AND saisie_le >= :depuis";
    public static final String AVANT = " AND saisie_le < :avant";
    public static final String PORTEE = " AND site_id IN (:sites)";
    public static final String PLUS_RECENTES = " ORDER BY saisie_le DESC, id DESC LIMIT :taille OFFSET :decalage";
    /**
     * Saisies de plusieurs sites sur une fenêtre (VF-34b), par site puis de la plus ancienne à la plus récente ; une de plus que la
     * borne signale le dépassement.
     */
    public static final String PUBLIEES = COLONNES + SOURCE + PORTEE + DEPUIS + AVANT + " ORDER BY site_id, saisie_le, id LIMIT :limite";

    private TracesSaisiesSql() {
    }
}
