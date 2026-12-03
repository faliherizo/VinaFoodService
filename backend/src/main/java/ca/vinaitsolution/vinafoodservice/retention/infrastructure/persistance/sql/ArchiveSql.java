package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.sql;

/** Lecture de l'archive (MT-08 c) : paramètres nommés seulement, tenant toujours filtré, RLS en second rideau. */
public final class ArchiveSql {

    static final String COLONNES = "SELECT id, famille, categorie, source_id, reference_le, archive_le";
    static final String FILTRE = " FROM archive.document WHERE locataire_id = :locataire";
    public static final String CATEGORIE = " AND categorie = :categorie";
    public static final String PAGE = " ORDER BY archive_le DESC, id LIMIT :limite OFFSET :decalage";
    public static final String DENOMBREMENT = "SELECT count(*)" + FILTRE;
    public static final String LISTE = COLONNES + FILTRE;
    public static final String CONTENU = COLONNES + ", contenu::text AS contenu" + FILTRE + " AND id = :document";

    private ArchiveSql() {
    }
}
