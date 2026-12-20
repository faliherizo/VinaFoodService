package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.sql;

/** Écritures des abonnements et des avis d'alertes (VF-50, ADR 0178), paramétrées. */
public final class AbonnementsAlertesSql {

    public static final String EFFACEMENT_ABONNEMENT = "DELETE FROM pilotage.abonnement_alerte "
            + "WHERE locataire_id = :locataire AND abonne_nature = :nature AND abonne = :abonne";

    public static final String INSERTION_CIBLE = "INSERT INTO pilotage.abonnement_alerte "
            + "(locataire_id, id, abonne_nature, abonne, site_id, type, modifie_par, modifie_le) "
            + "VALUES (:locataire, gen_random_uuid(), :nature, :abonne, CAST(:site AS uuid), :type, :par, :le)";

    /** Un seul avis par alerte et par destinataire : un doublon, même concurrent, est ignoré. */
    public static final String INSERTION_AVIS = "INSERT INTO pilotage.avis_alerte "
            + "(locataire_id, id, destinataire, cle, type, site_id, emis_le) VALUES (:locataire, :id, :destinataire, :cle, :type, :site, :le) "
            + "ON CONFLICT (locataire_id, cle, destinataire) DO NOTHING";

    public static final String LECTURE_AVIS = "UPDATE pilotage.avis_alerte SET lu_le = COALESCE(lu_le, :le) "
            + "WHERE locataire_id = :locataire AND id = :id AND destinataire = :destinataire";

    private AbonnementsAlertesSql() {
    }
}
