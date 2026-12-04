package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.NouveauLieuStockageDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.LieuStockageReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.OuvrirLieuStockageCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.OuvrirLieuStockageGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerLieuxStockageRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerLieuxStockageGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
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

/** Lieux de stockage d'un site (VF-01a, CA-3). */
@RestController
@RequestMapping("/api/v1/installations/{id}/lieux-stockage")
public class LieuStockageController {

    private final ContexteLocataire contexte;
    private final OuvrirLieuStockageGestionnaire creation;
    private final ListerLieuxStockageGestionnaire liste;

    public LieuStockageController(ContexteLocataire contexte, OuvrirLieuStockageGestionnaire creation, ListerLieuxStockageGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<LieuStockageReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerLieuxStockageRequete(contexte.locataireId(), new InstallationId(id))).stream()
                .map(OrganisationMappeur::lieuStockage).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@PathVariable UUID id, @RequestBody NouveauLieuStockageDemande demande) {
        LieuStockageId lieu = creation.traiter(new OuvrirLieuStockageCommande(contexte.locataireId(), new InstallationId(id),
                demande.code(), demande.nom(), Optional.ofNullable(demande.typeId()).map(TypeLieuId::new)));
        return ResponseEntity.created(URI.create("/api/v1/installations/" + id + "/lieux-stockage/" + lieu.valeur()))
                .body(new IdentifiantCreeReponse(lieu.valeur()));
    }
}
