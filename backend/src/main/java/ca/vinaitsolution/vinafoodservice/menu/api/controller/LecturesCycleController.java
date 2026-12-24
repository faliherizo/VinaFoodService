package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ControlesReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CoutPrevisionnelReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ModificationMenuReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CompositionMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CoutMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ControlerCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CoutPrevisionnelRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.HistoriqueCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ControlerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CoutPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.HistoriqueCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Lectures d'un cycle (VF-08) : historique des remplacements (EF-27), contrôle par les règles de composition (EF-20 à EF-22) et
 * coût prévisionnel par convive (EF-11) ; 404 pour un cycle inconnu, d'un autre tenant ou hors portée.
 */
@RestController
public class LecturesCycleController {

    private final ContexteLocataire contexte;
    private final HistoriqueCycleGestionnaire historique;
    private final ControlerCycleGestionnaire controles;
    private final CoutPrevisionnelGestionnaire cout;

    public LecturesCycleController(ContexteLocataire contexte, HistoriqueCycleGestionnaire historique,
                                   ControlerCycleGestionnaire controles, CoutPrevisionnelGestionnaire cout) {
        this.contexte = contexte;
        this.historique = historique;
        this.controles = controles;
        this.cout = cout;
    }

    @GetMapping(MenusCycleController.CYCLE + "/modifications")
    @Operation(operationId = "listerModificationsMenu", summary = "Remplacements des repas du cycle, du plus récent au plus ancien")
    public PageReponse<ModificationMenuReponse> listerModifications(@PathVariable UUID id, @RequestParam(defaultValue = "1") int page,
                                                                    @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT)
                                                                    int taille) {
        return historique.traiter(new HistoriqueCycleRequete(contexte.locataireId(), new CycleId(id), new Pagination(page, taille)))
                .map(CompositionMenuMappeur::modifications).orElseThrow(CycleIntrouvable::new);
    }

    @GetMapping(MenusCycleController.CYCLE + "/controles")
    @Operation(operationId = "controlerCycle", summary = "Règles de composition actives appliquées au cycle, à la date des prix")
    public ControlesReponse controlerCycle(@PathVariable UUID id,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return controles.traiter(new ControlerCycleRequete(contexte.locataireId(), new CycleId(id), Optional.ofNullable(date)))
                .map(CompositionMenuMappeur::controles).orElseThrow(CycleIntrouvable::new);
    }

    @GetMapping(MenusCycleController.CYCLE + "/cout-previsionnel")
    @Operation(operationId = "coutPrevisionnelCycle", summary = "Coût prévisionnel par convive du cycle, à la date des prix")
    public CoutPrevisionnelReponse coutPrevisionnel(@PathVariable UUID id,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                    LocalDate date) {
        return cout.traiter(new CoutPrevisionnelRequete(contexte.locataireId(), new CycleId(id), Optional.ofNullable(date)))
                .map(CoutMenuMappeur::cout).orElseThrow(CycleIntrouvable::new);
    }
}
