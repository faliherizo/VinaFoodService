package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenaireLigneMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.PartenaireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Affectations des prestataires sous la portée RLS du tenant ; une affectation se lit toujours sous son partenaire. */
@Repository
public class AffectationRepositoryAdaptateur implements AffectationRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public AffectationRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(AffectationSite affectation) {
        portee.appliquer(affectation.locataire());
        jdbc.sql(PartenaireSql.INSERTION_AFFECTATION).param("locataire", affectation.locataire().valeur())
                .param("id", affectation.id().valeur()).param("partenaire", affectation.partenaire().valeur())
                .param("installation", affectation.installation().valeur()).param("debut", affectation.periode().debut())
                .param("fin", affectation.periode().fin().orElse(null)).update();
    }

    @Override
    @Transactional
    public void terminer(AffectationSite affectation) {
        portee.appliquer(affectation.locataire());
        int modifiees = jdbc.sql(PartenaireSql.FIN_AFFECTATION).param("locataire", affectation.locataire().valeur())
                .param("partenaire", affectation.partenaire().valeur()).param("id", affectation.id().valeur())
                .param("fin", affectation.periode().fin().orElse(null)).update();
        if (modifiees == 0) {
            throw new AffectationRefusee(AffectationRefusee.TERMINEE);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AffectationSite> charger(LocataireId locataire, PartenaireId partenaire, AffectationId affectation) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.AFFECTATION).param("locataire", locataire.valeur()).param("partenaire", partenaire.valeur())
                .param("id", affectation.valeur()).query((ligne, rang) -> PartenaireLigneMappeur.affectation(locataire, ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectationSite> duSite(LocataireId locataire, InstallationId installation) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.AFFECTATIONS_DU_SITE).param("locataire", locataire.valeur())
                .param("installation", installation.valeur())
                .query((ligne, rang) -> PartenaireLigneMappeur.affectation(locataire, ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectationSite> duPartenaireAuSite(LocataireId locataire, PartenaireId partenaire, InstallationId installation) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.AFFECTATIONS_AU_SITE).param("locataire", locataire.valeur())
                .param("partenaire", partenaire.valeur()).param("installation", installation.valeur())
                .query((ligne, rang) -> PartenaireLigneMappeur.affectation(locataire, ligne)).list();
    }
}
