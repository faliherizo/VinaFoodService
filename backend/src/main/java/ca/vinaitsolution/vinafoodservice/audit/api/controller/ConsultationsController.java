package ca.vinaitsolution.vinafoodservice.audit.api.controller;

import ca.vinaitsolution.vinafoodservice.audit.api.dto.ConsultationReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.ConsultationsDemande;
import ca.vinaitsolution.vinafoodservice.audit.api.mappeur.AuditMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerConsultationsRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerConsultationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Journal des consultations sensibles du tenant (MT-09 c, règle 1) : démasquages et exports nominatifs. */
@RestController
public class ConsultationsController {

    private final ContexteLocataire contexte;
    private final ListerConsultationsGestionnaire liste;

    public ConsultationsController(ContexteLocataire contexte, ListerConsultationsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/audit/consultations")
    public PageReponse<ConsultationReponse> lister(@ParameterObject @ModelAttribute ConsultationsDemande demande) {
        CriteresConsultations criteres = new CriteresConsultations(Optional.ofNullable(demande.acteur()).map(String::strip)
                .filter(acteur -> !acteur.isEmpty()), Optional.ofNullable(demande.debut()), Optional.ofNullable(demande.fin()));
        return AuditMappeur.page(liste.traiter(new ListerConsultationsRequete(contexte.locataireId(), criteres,
                AuditMappeur.pagination(demande.page(), demande.taille()))), ConsultationsController::reponse);
    }

    private static ConsultationReponse reponse(ConsultationVue vue) {
        return new ConsultationReponse(vue.id(), vue.acteur(), vue.nature(), vue.personne(), vue.element(), vue.motif().orElse(null),
                vue.horodatage());
    }
}
