package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CalendrierReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.MenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CalendrierCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CalendrierCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Calendrier d'un cycle : jour du cycle, journée d'exception et contingents présents, date par date (VF-07b, CA-10). */
@RestController
public class CalendrierCycleController {

    private final ContexteLocataire contexte;
    private final CalendrierCycleGestionnaire calendrier;

    public CalendrierCycleController(ContexteLocataire contexte, CalendrierCycleGestionnaire calendrier) {
        this.contexte = contexte;
        this.calendrier = calendrier;
    }

    @GetMapping("/api/v1/menu/cycles/{id}/calendrier")
    @LectureComposeeBornee(borne = "période de 1 à 62 jours")
    public CalendrierReponse calendrierCycle(@PathVariable UUID id,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        return MenuMappeur.calendrier(calendrier.traiter(new CalendrierCycleRequete(contexte.locataireId(), new CycleId(id),
                Optional.ofNullable(du), Optional.ofNullable(au))));
    }
}
