package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCanalRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;

import java.util.Optional;

/** Canal d'envoi d'un fournisseur du tenant ; version 0 s'il n'a jamais été réglé ; vide pour un fournisseur inconnu (404). */
public class LireCanalGestionnaire {

    private final CanalFournisseurLecture canaux;
    private final FournisseursApprovisionnement fournisseurs;

    public LireCanalGestionnaire(CanalFournisseurLecture canaux, FournisseursApprovisionnement fournisseurs) {
        this.canaux = canaux;
        this.fournisseurs = fournisseurs;
    }

    public Optional<CanalVue> traiter(LireCanalRequete requete) {
        return fournisseurs.fournisseur(requete.locataire(), requete.fournisseur())
                .map(trouve -> canaux.canal(requete.locataire(), requete.fournisseur()).orElse(CanalVue.JAMAIS_REGLE));
    }
}
