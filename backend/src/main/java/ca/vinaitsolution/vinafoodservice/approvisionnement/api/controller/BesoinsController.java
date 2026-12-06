package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.BesoinsReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.FournisseurSousContratReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ApprovisionnementMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.CalculerBesoinsRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerFournisseursRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.CalculerBesoinsGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerFournisseursGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Besoins calculés d'un site (EF-36 ; séquence S4) et fournisseurs sous contrat qui le desservent. */
@RestController
@RequestMapping(BesoinsController.CHEMIN)
public class BesoinsController {

    static final String CHEMIN = "/api/v1/approvisionnement/sites/{siteId}";

    private final ContexteLocataire contexte;
    private final CalculerBesoinsGestionnaire besoins;
    private final ListerFournisseursGestionnaire fournisseurs;

    public BesoinsController(ContexteLocataire contexte, CalculerBesoinsGestionnaire besoins, ListerFournisseursGestionnaire fournisseurs) {
        this.contexte = contexte;
        this.besoins = besoins;
        this.fournisseurs = fournisseurs;
    }

    @GetMapping("/besoins")
    @Operation(operationId = "calculerBesoins",
            summary = "Besoins du site : menus approuvés × présences prévues − stock disponible − quantités en attente")
    public BesoinsReponse calculerBesoins(@PathVariable UUID siteId, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        return ApprovisionnementMappeur.besoins(besoins.traiter(new CalculerBesoinsRequete(contexte.locataireId(), new SiteId(siteId),
                du, au)));
    }

    @GetMapping("/fournisseurs")
    @Operation(operationId = "listerFournisseursDuSite", summary = "Fournisseurs sous contrat qui desservent le site au jour donné")
    public List<FournisseurSousContratReponse> listerFournisseursDuSite(@PathVariable UUID siteId,
                                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                             LocalDate jour) {
        return fournisseurs.traiter(new ListerFournisseursRequete(contexte.locataireId(), new SiteId(siteId), Optional.ofNullable(jour)))
                .stream().map(fournisseur -> new FournisseurSousContratReponse(fournisseur.id(), fournisseur.nom())).toList();
    }
}
