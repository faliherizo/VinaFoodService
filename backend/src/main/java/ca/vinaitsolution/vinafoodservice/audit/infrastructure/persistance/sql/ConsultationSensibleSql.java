package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql;

public final class ConsultationSensibleSql {

    public static final String INSERTION = "INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, "
            + "personne_id, element_id, motif, horodatage) VALUES (:locataire, :id, :acteur, :nature, :personne, "
            + ":element, :motif, :horodatage)";

    /** Lecture du journal (MT-09 c) : fragments constants assemblés selon les filtres présents. */
    public static final String COLONNES = "SELECT id, acteur, nature, personne_id, element_id, motif, horodatage";
    public static final String COMPTER = "SELECT count(*)";
    public static final String SOURCE = " FROM audit.consultation_sensible WHERE locataire_id = :locataire";
    public static final String ACTEUR = " AND acteur = :acteur";
    public static final String DEPUIS = " AND horodatage >= :depuis";
    public static final String AVANT = " AND horodatage < :avant";
    public static final String PLUS_RECENTES = " ORDER BY horodatage DESC, id LIMIT :taille OFFSET :decalage";

    /** Activité d'un acteur (ST-12 a) : consultations, personnes distinctes, première consultation de la période. */
    public static final String ACTIVITE = "SELECT count(*) AS consultations, count(DISTINCT personne_id) AS personnes, min(horodatage) AS premiere "
            + "FROM audit.consultation_sensible WHERE locataire_id = :locataire AND acteur = :acteur AND nature = :nature "
            + "AND horodatage >= :depuis";

    private ConsultationSensibleSql() {
    }
}
