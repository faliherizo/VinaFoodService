package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ContingentReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.NouveauContingentDemande;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.NouvelleCeduleDemande;
import ca.vinaitsolution.vinafoodservice.prevision.api.mappeur.PrevisionMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.CreerContingentCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.DefinirCeduleCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.CreerContingentGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DefinirCeduleGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerContingentsRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerContingentsGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contingents du tenant et leurs cédules (VF-07a). */
@RestController
@RequestMapping(ContingentController.CHEMIN)
public class ContingentController {

    static final String CHEMIN = "/api/v1/prevision/contingents";

    private final ContexteLocataire contexte;
    private final Gestionnaires gestionnaires;

    /** Cas d'utilisation servis par la ressource. */
    public record Gestionnaires(CreerContingentGestionnaire creation, DefinirCeduleGestionnaire cedule,
                                ListerContingentsGestionnaire liste) {
    }

    public ContingentController(ContexteLocataire contexte, CreerContingentGestionnaire creation, DefinirCeduleGestionnaire cedule,
                                ListerContingentsGestionnaire liste) {
        this.contexte = contexte;
        this.gestionnaires = new Gestionnaires(creation, cedule, liste);
    }

    @GetMapping
    @ReferentielBorne
    public List<ContingentReponse> listerContingents() {
        return gestionnaires.liste().traiter(new ListerContingentsRequete(contexte.locataireId())).stream()
                .map(PrevisionMappeur::contingent).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creerContingent(@RequestBody NouveauContingentDemande demande) {
        ContingentId id = gestionnaires.creation().traiter(new CreerContingentCommande(contexte.locataireId(), demande.nom(),
                demande.effectif()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping("/{id}/cedules")
    public ResponseEntity<IdentifiantCreeReponse> definirCedule(@PathVariable UUID id, @RequestBody NouvelleCeduleDemande demande) {
        DefinirCeduleCommande.Horaire horaire = new DefinirCeduleCommande.Horaire(Optional.ofNullable(demande.siteId()),
                demande.joursPresents(), demande.joursAbsents(), Optional.ofNullable(demande.premiereArrivee()));
        CeduleId cedule = gestionnaires.cedule().traiter(new DefinirCeduleCommande(contexte.locataireId(), new ContingentId(id), horaire));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id + "/cedules/" + cedule.valeur()))
                .body(new IdentifiantCreeReponse(cedule.valeur()));
    }
}
