package ca.vinaitsolution.vinafoodservice.configuration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.ProfilTableauReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.RoleTableauReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.TableauDeBordDemande;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.TableauDeBordReponse;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirTableauDeBordCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.DefinirTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireTableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireTableauDeBordGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/** Composition par défaut du tableau de bord du tenant (MT-06 a, règles 3 et 5) et lecture de ses profils (VF-52). */
@RestController
@RequestMapping("/api/v1/configuration/tableau-de-bord")
public class TableauDeBordController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireTableauDeBordGestionnaire lecture;
    private final DefinirTableauDeBordGestionnaire definition;

    public TableauDeBordController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireTableauDeBordGestionnaire lecture,
                                   DefinirTableauDeBordGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public TableauDeBordReponse lire() {
        return lecture.traiter(new LireTableauDeBordRequete(contexte.locataireId()))
                .map(vue -> new TableauDeBordReponse(vue.indicateurs(), vue.disponibles(), vue.estParDefaut(), vue.profils().profils()
                        .stream().map(profil -> new ProfilTableauReponse(profil.id(), profil.nom(), profil.priorite(), profil.roles(),
                                profil.indicateurs(), profil.version())).toList(), vue.profils().roles().stream()
                        .map(role -> new RoleTableauReponse(role.id(), role.nom())).toList())).orElseThrow();
    }

    @PostMapping
    public ResponseEntity<Void> definir(@RequestBody TableauDeBordDemande demande) {
        List<String> indicateurs = Objects.requireNonNullElse(demande.indicateurs(), List.<String>of()).stream()
                .map(nom -> Objects.requireNonNullElse(nom, "")).toList();
        definition.traiter(new DefinirTableauDeBordCommande(contexte.locataireId(), indicateurs, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
