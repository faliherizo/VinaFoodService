package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.EntreeJournalAccesReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.AnnuaireMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerJournalAccesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerJournalAccesGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Journal des accès du tenant (10_securite §4, ADR 0045), du plus récent au plus ancien. */
@RestController
@RequestMapping(RoleController.ACCES + "/journal-acces")
public class JournalAccesController {

    private final ContexteLocataire contexte;
    private final ListerJournalAccesGestionnaire liste;

    public JournalAccesController(ContexteLocataire contexte, ListerJournalAccesGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping
    public PageReponse<EntreeJournalAccesReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return AnnuaireMappeur.journal(liste.traiter(new ListerJournalAccesRequete(contexte.locataireId(), new Pagination(page, taille))));
    }
}
