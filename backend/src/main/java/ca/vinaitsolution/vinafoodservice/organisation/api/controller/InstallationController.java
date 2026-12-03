package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.InstallationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.NouvelleInstallationDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerInstallationsRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerInstallationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/** Installations du tenant (MT-03) : liste et création. */
@RestController
@RequestMapping("/api/v1/installations")
public class InstallationController {

    private final ContexteLocataire contexte;
    private final CreerInstallationGestionnaire creation;
    private final ListerInstallationsGestionnaire liste;

    public InstallationController(ContexteLocataire contexte, CreerInstallationGestionnaire creation,
                                  ListerInstallationsGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<InstallationReponse> lister() {
        return liste.traiter(new ListerInstallationsRequete(contexte.locataireId())).stream()
                .map(OrganisationMappeur::installation).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@RequestBody NouvelleInstallationDemande demande) {
        InstallationId id = creation.traiter(new CreerInstallationCommande(contexte.locataireId(), demande.code(),
                demande.nom(), Optional.ofNullable(demande.activeDu()),
                Optional.ofNullable(demande.typeId()).map(TypeInstallationId::new)));
        return ResponseEntity.created(URI.create("/api/v1/installations/" + id.valeur()))
                .body(new IdentifiantCreeReponse(id.valeur()));
    }
}
