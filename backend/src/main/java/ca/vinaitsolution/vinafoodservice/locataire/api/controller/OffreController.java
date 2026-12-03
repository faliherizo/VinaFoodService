package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OffreCreeReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OffreDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OffreReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.OffreApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ModifierOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CreerOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ModifierOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerOffresRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerOffresGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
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

/** Catalogue des offres de la plateforme (MT-10 b) : liste, ajout, modification. */
@RestController
@RequestMapping(OffreController.CHEMIN)
public class OffreController {

    static final String CHEMIN = "/api/v1/plateforme/offres";

    private final ListerOffresGestionnaire liste;
    private final CreerOffreGestionnaire creation;
    private final ModifierOffreGestionnaire modification;

    public OffreController(ListerOffresGestionnaire liste, CreerOffreGestionnaire creation, ModifierOffreGestionnaire modification) {
        this.liste = liste;
        this.creation = creation;
        this.modification = modification;
    }

    @GetMapping
    public List<OffreReponse> lister() {
        return liste.traiter(new ListerOffresRequete()).stream().map(OffreApiMappeur::reponse).toList();
    }

    @PostMapping
    public ResponseEntity<OffreCreeReponse> creer(@RequestBody OffreDemande demande) {
        OffreId id = creation.traiter(new CreerOffreCommande(demande.code(), OffreApiMappeur.contenu(demande)));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new OffreCreeReponse(id.valeur()));
    }

    @PostMapping("/{id}")
    public ResponseEntity<Void> modifier(@PathVariable UUID id, @RequestBody OffreDemande demande) {
        modification.traiter(new ModifierOffreCommande(new OffreId(id), OffreApiMappeur.contenu(demande)));
        return ResponseEntity.noContent().build();
    }
}
