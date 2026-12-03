package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeLocataireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.LocataireLigneMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Écritures de la console plateforme : portée plateforme (ADR 0011), unicité du code garantie par la base. */
@Repository
public class LocataireRepositoryAdaptateur implements LocataireRepository {

    private final JdbcClient jdbc;
    private final PorteePlateforme portee;

    public LocataireRepositoryAdaptateur(JdbcClient jdbc, PorteePlateforme portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Locataire locataire) {
        portee.appliquer();
        try {
            jdbc.sql(LocataireSql.INSERTION).param("id", locataire.id().valeur())
                    .param("code", locataire.profil().code().valeur()).param("nom", locataire.profil().nom().valeur())
                    .param("langues", String.join(LocataireLigneMappeur.SEPARATEUR, locataire.profil().langues().valeurs()))
                    .param("fuseau", locataire.profil().fuseau().valeur())
                    .param("administrateur", locataire.administrateurInitial().valeur())
                    .param("motif", locataire.suspension().map(MotifSuspension::texte).orElse(null))
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeLocataireDejaUtilise();
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Locataire locataire) {
        portee.appliquer();
        jdbc.sql(LocataireSql.MISE_A_JOUR_SUSPENSION)
                .param("motif", locataire.suspension().map(MotifSuspension::texte).orElse(null))
                .param("id", locataire.id().valeur())
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Locataire> charger(LocataireId id) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.PAR_IDENTIFIANT).param("id", id.valeur())
                .query((ligne, rang) -> LocataireLigneMappeur.locataire(ligne)).optional();
    }
}
