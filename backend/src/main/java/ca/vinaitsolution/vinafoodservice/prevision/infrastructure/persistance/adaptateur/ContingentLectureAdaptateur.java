package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.ContingentLecture;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.CeduleVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentVue;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.CeduleDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.ContingentDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.CeduleJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ContingentJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PrevisionPersistanceMappeur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Projection des contingents et de leurs cédules : deux lectures bornées, assemblées en mémoire (aucune requête par contingent). */
@Component
public class ContingentLectureAdaptateur implements ContingentLecture {

    private final ContingentDepot contingents;
    private final CeduleDepot cedules;
    private final PorteeLocataire portee;

    public ContingentLectureAdaptateur(ContingentDepot contingents, CeduleDepot cedules, PorteeLocataire portee) {
        this.contingents = contingents;
        this.cedules = cedules;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<ContingentVue> contingents(LocataireId locataire) {
        portee.appliquer(locataire);
        List<ContingentJpa> lignes = contingents.findFirst200ByLocataireIdOrderByNomAscIdAsc(locataire.valeur());
        Map<UUID, List<CeduleVue>> parContingent = cedules.findFirst1000ByLocataireIdAndContingentIdInOrderByPremiereArriveeAscIdAsc(
                        locataire.valeur(), lignes.stream().map(ContingentJpa::id).toList()).stream()
                .collect(Collectors.groupingBy(CeduleJpa::contingentId,
                        Collectors.mapping(PrevisionPersistanceMappeur::vue, Collectors.toList())));
        return lignes.stream().map(ligne -> new ContingentVue(ligne.id(), ligne.nom(), ligne.effectif(),
                parContingent.getOrDefault(ligne.id(), List.of()))).toList();
    }
}
