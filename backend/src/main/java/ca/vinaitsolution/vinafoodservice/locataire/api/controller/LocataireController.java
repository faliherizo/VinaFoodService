package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.LocataireCreeReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.LocataireReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.NouveauLocataireDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.LocataireMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.InscrireLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireLocataireRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerLocatairesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerLocatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** Console plateforme (MT-01) : registre des tenants, inscription. */
@RestController
@RequestMapping(LocataireController.CHEMIN)
public class LocataireController {

    static final String CHEMIN = "/api/v1/plateforme/locataires";

    private final InscrireLocataireGestionnaire inscription;
    private final ListerLocatairesGestionnaire liste;
    private final LireLocataireGestionnaire lecture;

    public LocataireController(InscrireLocataireGestionnaire inscription, ListerLocatairesGestionnaire liste,
                               LireLocataireGestionnaire lecture) {
        this.inscription = inscription;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping
    public PageReponse<LocataireReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return LocataireMappeur.page(liste.traiter(new ListerLocatairesRequete(new Pagination(page, taille))));
    }

    @GetMapping("/{id}")
    public LocataireReponse lire(@PathVariable UUID id) {
        return lecture.traiter(new LireLocataireRequete(new LocataireId(id))).map(LocataireMappeur::reponse)
                .orElseThrow(LocataireIntrouvable::new);
    }

    @PostMapping
    public ResponseEntity<LocataireCreeReponse> inscrire(@RequestBody NouveauLocataireDemande demande) {
        LocataireId id = inscription.traiter(LocataireMappeur.commande(demande));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new LocataireCreeReponse(id.valeur()));
    }
}
