package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.MenuDuJourReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.MenuDuJourMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.MenuDuJourRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.MenuDuJourGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SiteMenuIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Menu du jour de l'espace résident (VF-42, ADR 0170) : menu approuvé du site, types de plat et allergènes, rien d'autre. */
@RestController
public class MenuDuJourController {

    static final String MENU_DU_JOUR = "/api/v1/menu/menu-du-jour";

    private final ContexteLocataire contexte;
    private final MenuDuJourGestionnaire menuDuJour;

    public MenuDuJourController(ContexteLocataire contexte, MenuDuJourGestionnaire menuDuJour) {
        this.contexte = contexte;
        this.menuDuJour = menuDuJour;
    }

    @GetMapping(MENU_DU_JOUR)
    @Operation(operationId = "lireMenuDuJour", summary = "Menu approuvé d'un site pour un jour (± 7 jours), par repas, avec allergènes")
    @ApiResponse(responseCode = "200", description = "Sites consultables, site et jour lus, menu publié ou non")
    @ApiResponse(responseCode = "400", description = "Jour hors de la fenêtre de ± 7 jours")
    @ApiResponse(responseCode = "404", description = "Site inconnu, fermé, hors de la portée ou d'un autre tenant")
    public MenuDuJourReponse lireMenuDuJour(@RequestParam(required = false) UUID siteId,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate jour) {
        return menuDuJour.traiter(new MenuDuJourRequete(contexte.locataireId(), Optional.ofNullable(siteId), Optional.ofNullable(jour)))
                .map(MenuDuJourMappeur::menu).orElseThrow(SiteMenuIntrouvable::new);
    }
}
