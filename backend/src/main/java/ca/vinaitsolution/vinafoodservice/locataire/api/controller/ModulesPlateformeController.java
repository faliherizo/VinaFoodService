package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.locataire.api.dto.ModuleConnuReponse;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerModulesConnusRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerModulesConnusGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catalogue des modules de la plateforme, pour composer une offre (MT-10 b). */
@RestController
@RequestMapping(ModulesPlateformeController.CHEMIN)
public class ModulesPlateformeController {

    static final String CHEMIN = "/api/v1/plateforme/modules";

    private final ListerModulesConnusGestionnaire liste;

    public ModulesPlateformeController(ListerModulesConnusGestionnaire liste) {
        this.liste = liste;
    }

    @GetMapping
    public List<ModuleConnuReponse> lister() {
        return liste.traiter(new ListerModulesConnusRequete()).stream()
                .map(vue -> new ModuleConnuReponse(vue.code(), vue.estSocle(), vue.dependances())).toList();
    }
}
