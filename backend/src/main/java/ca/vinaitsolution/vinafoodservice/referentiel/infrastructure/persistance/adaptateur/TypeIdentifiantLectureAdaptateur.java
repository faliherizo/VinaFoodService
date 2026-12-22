package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot.TypeIdentifiantDepot;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantJpaMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantVueMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Projections des types d'identifiant, bornées à {@link ReferentielBorne#MAXIMUM} par la requête elle-même. */
@Repository
public class TypeIdentifiantLectureAdaptateur implements TypeIdentifiantLecture {

    private final TypeIdentifiantDepot depot;
    private final PorteeLocataire portee;
    private final TypeIdentifiantJpaMappeur lignes;

    public TypeIdentifiantLectureAdaptateur(TypeIdentifiantDepot depot, PorteeLocataire portee, TypeIdentifiantJpaMappeur lignes) {
        this.depot = depot;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<TypeIdentifiantVue> lister(LocataireId locataire, boolean actifsSeulement) {
        portee.appliquer(locataire);
        return depot.lister(locataire.valeur(), actifsSeulement, Limit.of(ReferentielBorne.MAXIMUM)).stream()
                .map(lignes::enregistrement).map(TypeIdentifiantVueMappeur::vue).toList();
    }
}
