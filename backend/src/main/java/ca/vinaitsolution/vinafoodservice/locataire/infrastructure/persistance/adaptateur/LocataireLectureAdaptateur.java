package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.LocataireDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.LocataireEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.LocataireMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class LocataireLectureAdaptateur implements LocataireLecture {

    private final LocataireDepot depot;
    private final PorteePlateforme portee;

    public LocataireLectureAdaptateur(LocataireDepot depot, PorteePlateforme portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LocataireVue> lister(Pagination pagination) {
        portee.appliquer();
        org.springframework.data.domain.Page<LocataireEnregistrement> lue = depot.registre(PageRequest.of(pagination.page() - 1,
                pagination.taille()));
        return new Page<>(lue.map(LocataireMappeur::vue).getContent(), pagination.page(), pagination.taille(), lue.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocataireVue> parIdentifiant(LocataireId id) {
        portee.appliquer();
        return depot.parIdentifiant(id.valeur()).map(LocataireMappeur::vue);
    }
}
