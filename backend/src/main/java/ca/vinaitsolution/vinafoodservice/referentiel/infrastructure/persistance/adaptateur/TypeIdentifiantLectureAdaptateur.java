package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantLigneMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantVueMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql.TypeIdentifiantSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Projections des types d'identifiant, bornées à {@link ReferentielBorne#MAXIMUM} par la requête elle-même. */
@Repository
public class TypeIdentifiantLectureAdaptateur implements TypeIdentifiantLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final TypeIdentifiantLigneMappeur lignes;

    public TypeIdentifiantLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee,
                                            TypeIdentifiantLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<TypeIdentifiantVue> lister(LocataireId locataire, boolean actifsSeulement) {
        portee.appliquer(locataire);
        return jdbc.sql(TypeIdentifiantSql.LISTE)
                .param("locataire", locataire.valeur()).param("actifsSeulement", actifsSeulement)
                .param("limite", ReferentielBorne.MAXIMUM)
                .query(lignes).list().stream()
                .map(TypeIdentifiantVueMappeur::vue)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TypeIdentifiantVue> parCode(LocataireId locataire, String code) {
        portee.appliquer(locataire);
        return jdbc.sql(TypeIdentifiantSql.PAR_CODE)
                .param("locataire", locataire.valeur()).param("code", code)
                .query(lignes).optional()
                .map(TypeIdentifiantVueMappeur::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TypeIdentifiantVue> parIdentifiant(LocataireId locataire, TypeIdentifiantId id) {
        portee.appliquer(locataire);
        return jdbc.sql(TypeIdentifiantSql.PAR_IDENTIFIANT)
                .param("locataire", locataire.valeur()).param("id", id.valeur())
                .query(lignes).optional()
                .map(TypeIdentifiantVueMappeur::vue);
    }
}
