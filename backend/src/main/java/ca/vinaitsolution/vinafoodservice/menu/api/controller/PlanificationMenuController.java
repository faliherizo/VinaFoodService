package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CalageReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.JourneeThematiqueReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.MenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerJourneesThematiquesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ProposerCalageRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerJourneesThematiquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ProposerCalageGestionnaire;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Aides à la planification d'un cycle : durée proposée et expliquée (CA-8), journées thématiques du tenant (CA-9). */
@RestController
@RequestMapping("/api/v1/menu")
public class PlanificationMenuController {

    private final ContexteLocataire contexte;
    private final ProposerCalageGestionnaire calage;
    private final ListerJourneesThematiquesGestionnaire journees;

    public PlanificationMenuController(ContexteLocataire contexte, ProposerCalageGestionnaire calage,
                                       ListerJourneesThematiquesGestionnaire journees) {
        this.contexte = contexte;
        this.calage = calage;
        this.journees = journees;
    }

    @GetMapping("/calage")
    @LectureComposeeBornee(borne = "une date ; une cédule par contingent du site")
    public CalageReponse proposerCalage(@RequestParam(required = false) UUID siteId,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut) {
        return MenuMappeur.calage(calage.traiter(new ProposerCalageRequete(contexte.locataireId(), Optional.ofNullable(siteId),
                Optional.ofNullable(debut))));
    }

    @GetMapping("/journees-thematiques")
    @ReferentielBorne
    public List<JourneeThematiqueReponse> listerJourneesThematiques() {
        return journees.traiter(new ListerJourneesThematiquesRequete(contexte.locataireId())).stream().map(MenuMappeur::journee)
                .toList();
    }
}
