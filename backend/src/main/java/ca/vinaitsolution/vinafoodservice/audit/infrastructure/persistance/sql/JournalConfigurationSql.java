package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql;

/**
 * Lectures du journal de configuration (MT-05). Fragments fixes assemblés selon les filtres présents ; toute valeur passe en
 * paramètre nommé, jamais dans le texte.
 */
public final class JournalConfigurationSql {

    public static final String COLONNES = "SELECT rang, horodatage, acteur, domaine, objet, version, contenu::text AS contenu, "
            + "empreinte_precedente, empreinte";
    public static final String COMPTER = "SELECT count(*)";
    public static final String SOURCE = " FROM audit.entree_journal_configuration WHERE locataire_id = :locataire";
    public static final String FAMILLE = " AND (famille = :famille OR starts_with(famille, :prefixe))";
    public static final String OBJET = " AND objet = :objet";
    public static final String ACTEUR = " AND acteur = :acteur";
    public static final String DEPUIS = " AND horodatage >= :depuis";
    public static final String AVANT = " AND horodatage < :avant";
    public static final String VERSIONS = " AND famille = :famille AND objet = :objet";
    public static final String VERSION = " AND famille = :famille AND objet = :objet AND version = :version";
    public static final String PLUS_RECENTS = " ORDER BY rang DESC LIMIT :taille OFFSET :decalage";
    public static final String PAR_VERSION = " ORDER BY version DESC LIMIT :taille OFFSET :decalage";
    public static final String PAR_RANG = " ORDER BY rang LIMIT :taille OFFSET :decalage";

    private JournalConfigurationSql() {
    }
}
