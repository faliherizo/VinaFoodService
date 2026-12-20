package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.NouveauTypeIdentifiantDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.TypeIdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.TypeIdentifiantReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur.TypeIdentifiantMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerTypesIdentifiantRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerTypesIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Console d'administration du tenant : liste et création des types d'identifiant des personnes (UI-33, ST-13). */
@RestController
@RequestMapping("/api/v1/referentiels/types-identifiant")
public class TypeIdentifiantController {

    private final ContexteLocataire contexte;
    private final CreerTypeIdentifiantGestionnaire creation;
    private final ListerTypesIdentifiantGestionnaire liste;

    public TypeIdentifiantController(ContexteLocataire contexte, CreerTypeIdentifiantGestionnaire creation,
                                     ListerTypesIdentifiantGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<TypeIdentifiantReponse> lister(@RequestParam(defaultValue = "false") boolean actifsSeulement) {
        return liste.traiter(new ListerTypesIdentifiantRequete(contexte.locataireId(), actifsSeulement)).stream()
                .map(TypeIdentifiantMappeur::reponse)
                .toList();
    }

    @PostMapping
    public ResponseEntity<TypeIdentifiantCreeReponse> creer(@RequestBody NouveauTypeIdentifiantDemande demande) {
        TypeIdentifiantId id = creation.traiter(TypeIdentifiantMappeur.commande(contexte.locataireId(), demande));
        return ResponseEntity.created(URI.create("/api/v1/referentiels/types-identifiant/" + id.valeur()))
                .body(new TypeIdentifiantCreeReponse(id.valeur()));
    }
}
