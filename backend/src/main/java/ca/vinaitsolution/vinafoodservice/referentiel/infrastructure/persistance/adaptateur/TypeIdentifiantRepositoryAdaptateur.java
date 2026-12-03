package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeTypeIdentifiantDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.enregistrement.TypeIdentifiantEnregistrement;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantLigneMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql.TypeIdentifiantSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Chaque requête filtre explicitement sur le tenant ; la RLS le garantit en second rideau (ADR 0004). */
@Repository
public class TypeIdentifiantRepositoryAdaptateur implements TypeIdentifiantRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final TypeIdentifiantLigneMappeur lignes;

    public TypeIdentifiantRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee,
                                               TypeIdentifiantLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @Transactional
    public void ajouter(TypeIdentifiant type) {
        portee.appliquer(type.locataire());
        TypeIdentifiantEnregistrement ligne = TypeIdentifiantPersistanceMappeur.enregistrement(type);
        try {
            jdbc.sql(TypeIdentifiantSql.INSERTION)
                    .param("id", ligne.id()).param("locataire", ligne.locataireId()).param("code", ligne.code())
                    .param("libelles", lignes.libelles(ligne.libelles())).param("portee", ligne.portee())
                    .param("algorithme", ligne.algorithmeValidation()).param("parametre", ligne.parametreValidation())
                    .param("sensibilite", ligne.sensibilite()).param("visibles", ligne.caracteresVisibles())
                    .param("unique", ligne.estUnique()).param("motif", ligne.exigeMotifDemasquage())
                    .param("actif", ligne.estActif()).param("justification", ligne.justificationActivation())
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeTypeIdentifiantDejaUtilise();
        }
    }

    @Override
    @Transactional
    public void mettreAJour(TypeIdentifiant type) {
        portee.appliquer(type.locataire());
        TypeIdentifiantEnregistrement ligne = TypeIdentifiantPersistanceMappeur.enregistrement(type);
        jdbc.sql(TypeIdentifiantSql.MISE_A_JOUR_ACTIVATION)
                .param("actif", ligne.estActif()).param("justification", ligne.justificationActivation())
                .param("locataire", ligne.locataireId()).param("id", ligne.id())
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TypeIdentifiant> charger(LocataireId locataire, TypeIdentifiantId id) {
        portee.appliquer(locataire);
        return jdbc.sql(TypeIdentifiantSql.PAR_IDENTIFIANT)
                .param("locataire", locataire.valeur()).param("id", id.valeur())
                .query(lignes).optional()
                .map(TypeIdentifiantPersistanceMappeur::agregat);
    }
}
