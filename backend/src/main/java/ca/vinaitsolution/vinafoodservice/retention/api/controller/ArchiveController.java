package ca.vinaitsolution.vinafoodservice.retention.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.ContenuArchiveReponse;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.DocumentArchiveReponse;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ConsulterArchiveRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerArchivesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ConsulterArchiveGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerArchivesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DocumentArchiveIntrouvable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Archive du tenant (MT-08 c, règle 2) : documents paginés, filtrés par catégorie, et contenu d'un document. */
@RestController
@RequestMapping("/api/v1/retention/archives")
public class ArchiveController {

    private final ContexteLocataire contexte;
    private final ListerArchivesGestionnaire liste;
    private final ConsulterArchiveGestionnaire consultation;

    public ArchiveController(ContexteLocataire contexte, ListerArchivesGestionnaire liste, ConsulterArchiveGestionnaire consultation) {
        this.contexte = contexte;
        this.liste = liste;
        this.consultation = consultation;
    }

    @GetMapping
    public PageReponse<DocumentArchiveReponse> lister(@RequestParam(required = false) String categorie,
                                                      @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int taille) {
        Page<DocumentArchiveVue> lus = liste.traiter(new ListerArchivesRequete(contexte.locataireId(), Optional.ofNullable(categorie),
                new Pagination(page, taille)));
        return new PageReponse<>(lus.elements().stream().map(ArchiveController::reponse).toList(), lus.page(), lus.taille(), lus.total(),
                lus.totalPages());
    }

    @GetMapping("/{id}")
    public ContenuArchiveReponse consulter(@PathVariable UUID id) {
        return consultation.traiter(new ConsulterArchiveRequete(contexte.locataireId(), id))
                .map(vue -> new ContenuArchiveReponse(reponse(vue.document()), vue.contenu())).orElseThrow(DocumentArchiveIntrouvable::new);
    }

    private static DocumentArchiveReponse reponse(DocumentArchiveVue vue) {
        return new DocumentArchiveReponse(vue.id(), vue.famille(), vue.categorie(), vue.sourceId(), vue.referenceLe(), vue.archiveLe());
    }
}
