package ca.vinaitsolution.vinafoodservice.incident.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.EvenementSecuriteReponse;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.RapportDemande;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.RubriquesDemande;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireEvenementSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.ListerEvenementsSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireEvenementSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.ListerEvenementsSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementIntrouvable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Registre des événements de sécurité du tenant et fiche d'un événement (ST-12 a, règle 5). */
@RestController
@RequestMapping("/api/v1/securite/evenements")
public class EvenementsSecuriteController {

    private final ContexteLocataire contexte;
    private final ListerEvenementsSecuriteGestionnaire liste;
    private final LireEvenementSecuriteGestionnaire lecture;

    public EvenementsSecuriteController(ContexteLocataire contexte, ListerEvenementsSecuriteGestionnaire liste,
                                        LireEvenementSecuriteGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping
    public PageReponse<EvenementSecuriteReponse> lister(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int taille) {
        Page<EvenementSecuriteVue> lus = liste.traiter(new ListerEvenementsSecuriteRequete(contexte.locataireId(), new Pagination(page, taille)));
        return new PageReponse<>(lus.elements().stream().map(EvenementsSecuriteController::reponse).toList(), lus.page(), lus.taille(),
                lus.total(), lus.totalPages());
    }

    @GetMapping("/{id}")
    public EvenementSecuriteReponse lire(@PathVariable UUID id) {
        return lecture.traiter(new LireEvenementSecuriteRequete(contexte.locataireId(), id.toString())).map(EvenementsSecuriteController::reponse)
                .orElseThrow(EvenementIntrouvable::new);
    }

    static EvenementSecuriteReponse reponse(EvenementSecuriteVue vue) {
        var r = vue.rubriques();
        return new EvenementSecuriteReponse(vue.id(), vue.nature(), vue.acteurEnCause(), vue.signaleLe(), vue.statut(), vue.facteurs()
                .map(f -> new EvenementSecuriteReponse.FacteursDetection(f.nombre(), f.seuil(), f.fenetreMinutes())).orElse(null), new RubriquesDemande(
                r.renseignementsVises(), r.circonstances(), r.periodeDebut(), r.periodeFin(), r.priseConnaissance(), r.personnesConcernees(),
                r.personnesAuQuebec(), r.mesures()), vue.rapport().map(rapport -> new RapportDemande(rapport.causes(), rapport.actions(),
                rapport.mesuresPreventives())).orElse(null), vue.closLe().orElse(null));
    }
}
