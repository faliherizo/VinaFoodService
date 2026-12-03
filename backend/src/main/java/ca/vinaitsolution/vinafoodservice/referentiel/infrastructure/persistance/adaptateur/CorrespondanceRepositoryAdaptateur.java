package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CollisionCorrespondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceRemplacee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CatalogueLigneMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql.CatalogueSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.Optional;

/**
 * L'index unique partiel (correspondances non fermées) tranche les créations concurrentes ; la fermeture conditionnelle
 * ({@code effet_au IS NULL}) tranche les remplacements concurrents.
 */
@Repository
public class CorrespondanceRepositoryAdaptateur implements CorrespondanceRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final CatalogueLigneMappeur lignes;

    public CorrespondanceRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee, CatalogueLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @Transactional
    public void ajouter(Correspondance correspondance) {
        portee.appliquer(correspondance.locataire());
        inserer(correspondance);
    }

    @Override
    @Transactional
    public void remplacer(Correspondance fermee, Correspondance remplacante) {
        portee.appliquer(fermee.locataire());
        int fermees = jdbc.sql(CatalogueSql.FERMETURE_CORRESPONDANCE)
                .param("effetAu", fermee.periode().effetAu().orElseThrow())
                .param("locataire", fermee.locataire().valeur()).param("id", fermee.id().valeur())
                .update();
        if (fermees == 0) {
            throw new CorrespondanceRemplacee();
        }
        inserer(remplacante);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Correspondance> charger(LocataireId locataire, CorrespondanceId id) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.CORRESPONDANCE).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> lignes.correspondance(ligne)).optional();
    }

    private void inserer(Correspondance correspondance) {
        try {
            jdbc.sql(CatalogueSql.INSERTION_CORRESPONDANCE).param("locataire", correspondance.locataire().valeur())
                    .param("id", correspondance.id().valeur()).param("catalogue", correspondance.identite().catalogue().valeur())
                    .param("systeme", correspondance.origine().systeme().valeur())
                    .param("code", correspondance.origine().code().valeur())
                    .param("valeur", correspondance.cible().valeur())
                    .param("effetDu", correspondance.periode().effetDu())
                    .param("effetAu", correspondance.periode().effetAu().orElse(null), Types.DATE)
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CollisionCorrespondance();
        }
    }
}
