package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql;

/** Requêtes des organisations partenaires et de leurs affectations, toujours bornées au tenant (et à la RLS). */
public final class PartenaireSql {

    public static final String INSERTION_PARTENAIRE = "INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom, "
            + "numero_externe) VALUES (:locataire, :id, :nature, :code, :nom, :numero)";
    static final String REQUETE_PARTENAIRE = "SELECT id, nature, code, nom, numero_externe FROM organisation.partenaire "
            + "WHERE locataire_id = :locataire";
    public static final String PARTENAIRE = REQUETE_PARTENAIRE + " AND id = :id";
    public static final String PARTENAIRES = REQUETE_PARTENAIRE + " ORDER BY code LIMIT :limite";

    public static final String INSERTION_AFFECTATION = "INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, "
            + "installation_id, debut, fin) VALUES (:locataire, :id, :partenaire, :installation, :debut, :fin)";
    public static final String FIN_AFFECTATION = "UPDATE organisation.affectation_site SET fin = :fin, modifie_le = now() "
            + "WHERE locataire_id = :locataire AND partenaire_id = :partenaire AND id = :id AND fin IS NULL";
    static final String REQUETE_AFFECTATION = "SELECT id, partenaire_id, installation_id, debut, fin FROM organisation.affectation_site "
            + "WHERE locataire_id = :locataire AND partenaire_id = :partenaire";
    public static final String AFFECTATION = REQUETE_AFFECTATION + " AND id = :id";
    public static final String AFFECTATIONS_AU_SITE = REQUETE_AFFECTATION + " AND installation_id = :installation";
    /** Toutes les affectations d'un site, tous prestataires confondus (fermeture du site, VF-01d). */
    public static final String AFFECTATIONS_DU_SITE = "SELECT id, partenaire_id, installation_id, debut, fin "
            + "FROM organisation.affectation_site WHERE locataire_id = :locataire AND installation_id = :installation ORDER BY debut, id";
    public static final String AFFECTATIONS = REQUETE_AFFECTATION + " ORDER BY debut DESC, id LIMIT :limite";
    /** Fin exclue : l'accès au site cesse dès le jour de fin. */
    public static final String SITES_DESSERVIS = "SELECT DISTINCT installation_id FROM organisation.affectation_site "
            + "WHERE locataire_id = :locataire AND partenaire_id = :partenaire AND debut <= :jour AND (fin IS NULL OR fin > :jour) "
            + "ORDER BY installation_id LIMIT :limite";

    private PartenaireSql() {
    }
}
