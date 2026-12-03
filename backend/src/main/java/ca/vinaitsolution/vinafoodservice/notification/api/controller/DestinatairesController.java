package ca.vinaitsolution.vinafoodservice.notification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.notification.api.dto.DestinatairesDemande;
import ca.vinaitsolution.vinafoodservice.notification.api.dto.DestinatairesReponse;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.DefinirDestinatairesCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.DefinirDestinatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.LireDestinatairesRequete;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire.LireDestinatairesGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Destinataires des notifications du tenant (MT-08 a, règle 1). */
@RestController
@RequestMapping("/api/v1/notifications/destinataires")
public class DestinatairesController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireDestinatairesGestionnaire lecture;
    private final DefinirDestinatairesGestionnaire definition;

    public DestinatairesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireDestinatairesGestionnaire lecture,
                                   DefinirDestinatairesGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public DestinatairesReponse lire() {
        return lecture.traiter(new LireDestinatairesRequete(contexte.locataireId()))
                .map(vue -> new DestinatairesReponse(vue.parType(), vue.types())).orElseThrow();
    }

    @PostMapping
    public ResponseEntity<Void> definir(@RequestBody DestinatairesDemande demande) {
        Map<String, List<String>> destinataires = Objects.requireNonNullElse(demande.destinataires(), Map.<String, List<String>>of())
                .entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey(), entree -> adresses(entree.getValue())));
        definition.traiter(new DefinirDestinatairesCommande(contexte.locataireId(), destinataires, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    private static List<String> adresses(List<String> adresses) {
        return Objects.requireNonNullElse(adresses, List.<String>of()).stream().map(adresse -> Objects.requireNonNullElse(adresse, "")).toList();
    }
}
