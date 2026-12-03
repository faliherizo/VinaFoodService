package ca.vinaitsolution.vinafoodservice.audit.api.controller;

import ca.vinaitsolution.vinafoodservice.audit.api.dto.EntreeJournalReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.JournalDemande;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.VersionJournalReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.mappeur.AuditMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.LireVersionsRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerJournalRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.LireVersionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerJournalGestionnaire;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Journal de configuration du tenant (MT-05, règle 4) : consultation filtrée et paginée, versions d'un objet et leurs écarts. */
@RestController
@RequestMapping(JournalConfigurationController.CHEMIN)
public class JournalConfigurationController {

    public static final String CHEMIN = "/api/v1/audit/configuration";

    private final ContexteLocataire contexte;
    private final ListerJournalGestionnaire liste;
    private final LireVersionsGestionnaire versions;

    public JournalConfigurationController(ContexteLocataire contexte, ListerJournalGestionnaire liste, LireVersionsGestionnaire versions) {
        this.contexte = contexte;
        this.liste = liste;
        this.versions = versions;
    }

    @GetMapping
    public PageReponse<EntreeJournalReponse> lister(@ParameterObject @ModelAttribute JournalDemande demande) {
        CriteresJournal criteres = new CriteresJournal(texte(demande.famille()), texte(demande.objet()), texte(demande.acteur()),
                Optional.ofNullable(demande.debut()), Optional.ofNullable(demande.fin()));
        return AuditMappeur.page(liste.traiter(new ListerJournalRequete(contexte.locataireId(), criteres,
                AuditMappeur.pagination(demande.page(), demande.taille()))), AuditMappeur::entree);
    }

    @GetMapping("/versions")
    public PageReponse<VersionJournalReponse> versions(@RequestParam(required = false) String famille,
                                                       @RequestParam(required = false) String objet,
                                                       @RequestParam(required = false) Integer page) {
        return AuditMappeur.page(versions.traiter(new LireVersionsRequete(contexte.locataireId(), Optional.ofNullable(famille),
                Optional.ofNullable(objet), AuditMappeur.pagination(page, null))), AuditMappeur::version);
    }

    private static Optional<String> texte(String valeur) {
        return Optional.ofNullable(valeur).map(String::strip).filter(texte -> !texte.isEmpty());
    }
}
