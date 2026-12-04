package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.EtatJetonScimReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.JetonScimEmisReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.EmettreJetonScimCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RevoquerJetonScimCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.EmettreJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RevoquerJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.JetonScimEmisVue;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Jeton SCIM du tenant (ADR 0111) : état, émission (rendu une seule fois, jamais mis en cache) et révocation. */
@RestController
@RequestMapping(JetonScimController.CHEMIN)
public class JetonScimController {

    static final String CHEMIN = RoleController.ACCES + "/scim";

    private final ContexteLocataire contexte;
    private final LireJetonScimGestionnaire lecture;
    private final EmettreJetonScimGestionnaire emission;
    private final RevoquerJetonScimGestionnaire revocation;

    public JetonScimController(ContexteLocataire contexte, LireJetonScimGestionnaire lecture, EmettreJetonScimGestionnaire emission,
                               RevoquerJetonScimGestionnaire revocation) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.emission = emission;
        this.revocation = revocation;
    }

    @GetMapping
    public EtatJetonScimReponse lire() {
        return lecture.traiter(new LireJetonScimRequete(contexte.locataireId()))
                .map(etat -> new EtatJetonScimReponse(true, etat.emisLe())).orElseGet(() -> new EtatJetonScimReponse(false, null));
    }

    @PostMapping("/jeton")
    public ResponseEntity<JetonScimEmisReponse> emettre() {
        JetonScimEmisVue emis = emission.traiter(new EmettreJetonScimCommande(contexte.locataireId()));
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(new JetonScimEmisReponse(emis.jeton(), emis.emisLe()));
    }

    @DeleteMapping("/jeton")
    public ResponseEntity<Void> revoquer() {
        revocation.traiter(new RevoquerJetonScimCommande(contexte.locataireId()));
        return ResponseEntity.noContent().build();
    }
}
