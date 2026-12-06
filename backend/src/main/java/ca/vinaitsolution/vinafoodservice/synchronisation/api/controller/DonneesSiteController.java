package ca.vinaitsolution.vinafoodservice.synchronisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.PaquetSiteReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SiteSynchronisableReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.mappeur.SynchronisationMappeur;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LirePaquetSiteRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.ListerSitesSynchronisationRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LirePaquetSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.ListerSitesSynchronisationGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Données de terrain à télécharger sur la tablette (VF-15 ; EF-38 ; ADR 0102) : sites permis, données d'un site et leur validité. */
@RestController
public class DonneesSiteController {

    private final ContexteLocataire contexte;
    private final ListerSitesSynchronisationGestionnaire sites;
    private final LirePaquetSiteGestionnaire paquets;

    public DonneesSiteController(ContexteLocataire contexte, ListerSitesSynchronisationGestionnaire sites,
                                 LirePaquetSiteGestionnaire paquets) {
        this.contexte = contexte;
        this.sites = sites;
        this.paquets = paquets;
    }

    @GetMapping("/api/v1/synchronisation/sites")
    @ReferentielBorne
    @Operation(operationId = "listerSitesSynchronisation", summary = "Sites actifs dont la personne peut télécharger les données")
    public List<SiteSynchronisableReponse> sites() {
        return sites.traiter(new ListerSitesSynchronisationRequete(contexte.locataireId())).stream()
                .map(site -> new SiteSynchronisableReponse(site.id(), site.nom())).toList();
    }

    @GetMapping("/api/v1/synchronisation/sites/{siteId}/paquet")
    @LectureComposeeBornee(borne = "un site ; ≤ 50 réceptions en cours, motifs de retour du catalogue, une prise (≤ 6 000 lignes)")
    @Operation(operationId = "telechargerPaquetSite",
            summary = "Données d'un site pour la tablette hors ligne : réceptions en cours, motifs de retour, prise en cours, validité")
    public PaquetSiteReponse paquet(@PathVariable UUID siteId) {
        return SynchronisationMappeur.paquet(paquets.traiter(new LirePaquetSiteRequete(contexte.locataireId(), siteId)));
    }
}
