package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenaireLigneMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.PartenaireSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Organisations partenaires sous la portée RLS du tenant : un partenaire d'un autre tenant n'existe pas. */
@Repository
public class PartenaireRepositoryAdaptateur implements PartenaireRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PartenaireRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(OrganisationPartenaire partenaire) {
        portee.appliquer(partenaire.locataire());
        try {
            jdbc.sql(PartenaireSql.INSERTION_PARTENAIRE).param("locataire", partenaire.locataire().valeur())
                    .param("id", partenaire.id().valeur()).param("nature", partenaire.nature().name())
                    .param("code", partenaire.description().code().valeur()).param("nom", partenaire.description().nom().valeur())
                    .param("numero", partenaire.numeroExterne().map(NumeroExterne::valeur).orElse(null)).update();
        } catch (DuplicateKeyException exception) {
            throw new CodeDejaUtilise(CodeDejaUtilise.PARTENAIRE);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrganisationPartenaire> charger(LocataireId locataire, PartenaireId partenaire) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.PARTENAIRE).param("locataire", locataire.valeur()).param("id", partenaire.valeur())
                .query((ligne, rang) -> PartenaireLigneMappeur.partenaire(locataire, ligne)).optional();
    }
}
