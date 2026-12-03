package ca.vinaitsolution.vinafoodservice.portabilite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.portabilite.api.dto.ExportReponse;
import ca.vinaitsolution.vinafoodservice.portabilite.application.requete.ListerExportsRequete;
import ca.vinaitsolution.vinafoodservice.portabilite.application.requete.gestionnaire.ListerExportsGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportVue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Registre des exports complets du tenant, du plus récent au plus ancien (MT-09 a, CA-4). */
@RestController
@RequestMapping("/api/v1/portabilite/exports")
public class RegistreExportsController {

    private final ContexteLocataire contexte;
    private final ListerExportsGestionnaire liste;

    public RegistreExportsController(ContexteLocataire contexte, ListerExportsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping
    public PageReponse<ExportReponse> lister(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int taille) {
        Page<ExportVue> lus = liste.traiter(new ListerExportsRequete(contexte.locataireId(), new Pagination(page, taille)));
        return new PageReponse<>(lus.elements().stream().map(vue -> new ExportReponse(vue.id(), vue.acteur(), vue.motif(), vue.demandeeLe()))
                .toList(), lus.page(), lus.taille(), lus.total(), lus.totalPages());
    }
}
