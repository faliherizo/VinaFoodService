package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql;

/** Prestataires des sites à un jour (VF-24) ; paramètres nommés, filtrée par tenant (RLS forcée en plus). */
public final class PrestatairesSitesSql {

    /** Une ligne par site : l'affectation commencée le plus tard si deux se recouvraient (unicité non garantie par la base, VF-01b). */
    public static final String PRESTATAIRES = "SELECT DISTINCT ON (a.installation_id) a.installation_id, p.id, p.nom "
            + "FROM organisation.affectation_site a JOIN organisation.partenaire p "
            + "ON p.locataire_id = a.locataire_id AND p.id = a.partenaire_id "
            + "WHERE a.locataire_id = :locataire AND p.nature = 'PRESTATAIRE' AND a.debut <= :jour AND (a.fin IS NULL OR a.fin > :jour) "
            + "ORDER BY a.installation_id, a.debut DESC LIMIT :limite";

    /** Affectations des prestataires qui touchent [du, au] : commencées au plus tard le dernier jour, finies après le premier. */
    public static final String AFFECTATIONS = "SELECT a.installation_id, p.id, p.nom, a.debut, a.fin "
            + "FROM organisation.affectation_site a JOIN organisation.partenaire p "
            + "ON p.locataire_id = a.locataire_id AND p.id = a.partenaire_id "
            + "WHERE a.locataire_id = :locataire AND p.nature = 'PRESTATAIRE' AND a.debut <= :au AND (a.fin IS NULL OR a.fin > :du) "
            + "ORDER BY a.installation_id, a.debut, p.id LIMIT :limite";

    private PrestatairesSitesSql() {
    }
}
