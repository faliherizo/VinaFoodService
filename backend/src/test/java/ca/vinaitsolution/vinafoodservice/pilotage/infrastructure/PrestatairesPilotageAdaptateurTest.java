package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.PrestatairesPilotageContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.UUID;

/**
 * Le contrat des affectations datées vues du pilotage sur PostgreSQL (VF-98) : partenaires prestataires et sites de l'organisation,
 * lus par le port publié {@code PrestatairesSites}, sous la RLS.
 */
class PrestatairesPilotageAdaptateurTest extends IntegrationPostgres implements PrestatairesPilotageContrat {

    @Autowired
    private PrestatairesPilotage prestataires;

    private final JdbcClient base = proprietaire();

    @Override
    public PrestatairesPilotage prestataires() {
        return prestataires;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void affecter(LocataireId locataire, AffectationPilotageVue affectation) {
        base.sql("""
                INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau)
                VALUES (:t, :id, :code, 'Camp', DATE '2020-01-01', 'America/Toronto') ON CONFLICT DO NOTHING
                """).param("t", locataire.valeur()).param("id", affectation.siteId())
                .param("code", affectation.siteId().toString().substring(0, 30)).update();
        base.sql("""
                INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom)
                VALUES (:t, :id, 'PRESTATAIRE', :code, :nom) ON CONFLICT DO NOTHING
                """).param("t", locataire.valeur()).param("id", affectation.prestataireId())
                .param("code", affectation.prestataireId().toString().substring(0, 30)).param("nom", affectation.nom()).update();
        base.sql("""
                INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut, fin)
                VALUES (:t, gen_random_uuid(), :partenaire, :site, :debut, :fin)
                """).param("t", locataire.valeur()).param("partenaire", affectation.prestataireId()).param("site", affectation.siteId())
                .param("debut", affectation.debut()).param("fin", affectation.fin().orElse(null)).update();
    }
}
