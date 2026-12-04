package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.NouveauPartenaireDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.PartenaireReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.PartenaireMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerPartenaireCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerPartenaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerPartenairesRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerPartenairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/** Organisations partenaires du tenant : liste et inscription (VF-01b, CA-1). */
@RestController
@RequestMapping(PartenaireController.CHEMIN)
public class PartenaireController {

    static final String CHEMIN = "/api/v1/organisations-partenaires";

    private final ContexteLocataire contexte;
    private final CreerPartenaireGestionnaire creation;
    private final ListerPartenairesGestionnaire liste;

    public PartenaireController(ContexteLocataire contexte, CreerPartenaireGestionnaire creation, ListerPartenairesGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<PartenaireReponse> lister() {
        return liste.traiter(new ListerPartenairesRequete(contexte.locataireId())).stream().map(PartenaireMappeur::partenaire).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@RequestBody NouveauPartenaireDemande demande) {
        PartenaireId id = creation.traiter(new CreerPartenaireCommande(contexte.locataireId(), demande.nature(), demande.code(),
                demande.nom(), Optional.ofNullable(demande.numeroExterne()).filter(numero -> !numero.isBlank())));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
