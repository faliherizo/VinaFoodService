package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.NouvelleUniteDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.UniteReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerUniteCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerUniteGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerUnitesRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerUnitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Unités d'une installation (MT-03). */
@RestController
@RequestMapping("/api/v1/installations/{id}/unites")
public class UniteController {

    private final ContexteLocataire contexte;
    private final CreerUniteGestionnaire creation;
    private final ListerUnitesGestionnaire liste;

    public UniteController(ContexteLocataire contexte, CreerUniteGestionnaire creation, ListerUnitesGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<UniteReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerUnitesRequete(contexte.locataireId(), new InstallationId(id))).stream()
                .map(OrganisationMappeur::unite).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@PathVariable UUID id, @RequestBody NouvelleUniteDemande demande) {
        UniteId unite = creation.traiter(new CreerUniteCommande(contexte.locataireId(), new InstallationId(id),
                demande.code(), demande.nom()));
        return ResponseEntity.created(URI.create("/api/v1/installations/" + id + "/unites/" + unite.valeur()))
                .body(new IdentifiantCreeReponse(unite.valeur()));
    }
}
