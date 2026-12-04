package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.NouvelleRegionDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.RegionReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerRegionCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerRegionGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerRegionsRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerRegionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Régions du tenant : liste et création (VF-01a, CA-1). */
@RestController
@RequestMapping("/api/v1/regions")
public class RegionController {

    private final ContexteLocataire contexte;
    private final CreerRegionGestionnaire creation;
    private final ListerRegionsGestionnaire liste;

    public RegionController(ContexteLocataire contexte, CreerRegionGestionnaire creation, ListerRegionsGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<RegionReponse> lister() {
        return liste.traiter(new ListerRegionsRequete(contexte.locataireId())).stream().map(OrganisationMappeur::region).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@RequestBody NouvelleRegionDemande demande) {
        RegionId id = creation.traiter(new CreerRegionCommande(contexte.locataireId(), demande.code(), demande.nom()));
        return ResponseEntity.created(URI.create("/api/v1/regions/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
