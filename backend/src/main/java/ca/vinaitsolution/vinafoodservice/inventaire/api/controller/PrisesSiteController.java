package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PriseDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CommencerPriseCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CommencerPriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.PrisesSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.PrisesSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/** Prises d'inventaire d'un site (EF-32) : liste et nouvelle prise, une seule en cours par site. */
@RestController
public class PrisesSiteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final PrisesSiteGestionnaire prises;
    private final CommencerPriseGestionnaire commencement;

    public PrisesSiteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, PrisesSiteGestionnaire prises,
                                CommencerPriseGestionnaire commencement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.prises = prises;
        this.commencement = commencement;
    }

    @GetMapping(SiteInventaireController.SITE + "/prises")
    @Operation(operationId = "listerPrisesInventaire", summary = "Prises d'inventaire d'un site, de la plus récente (EF-32)")
    public PageReponse<PriseReponse> prises(@PathVariable UUID siteId, @RequestParam(required = false) Integer page,
                                            @RequestParam(required = false) Integer taille) {
        return InventaireMappeur.page(prises.traiter(new PrisesSiteRequete(contexte.locataireId(), new SiteId(siteId),
                InventaireMappeur.pagination(page, taille))), InventaireMappeur::prise);
    }

    @PostMapping(SiteInventaireController.SITE + "/prises")
    @Operation(operationId = "commencerPriseInventaire", summary = "Commence une prise d'inventaire du site (EF-32)")
    public ResponseEntity<IdentifiantCreeReponse> commencer(@PathVariable UUID siteId, @RequestBody PriseDemande demande) {
        PriseId id = commencement.traiter(new CommencerPriseCommande(contexte.locataireId(), new SiteId(siteId),
                Optional.ofNullable(demande.periodiciteId()).map(PeriodiciteId::new), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(PrisesInventaireController.PRISE.replace("{priseId}", id.valeur().toString())))
                .body(new IdentifiantCreeReponse(id.valeur()));
    }
}
