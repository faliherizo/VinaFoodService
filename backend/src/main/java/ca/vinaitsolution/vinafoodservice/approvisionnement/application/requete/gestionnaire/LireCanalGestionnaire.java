package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCanalRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;

import java.util.Optional;

/**
 * Canal d'envoi d'un fournisseur du tenant ; version 0 s'il n'a jamais été réglé ; vide pour un fournisseur inconnu (404). Un
 * utilisateur rattaché à un fournisseur ne lit que le canal du sien : celui d'un concurrent lui est introuvable (ADR 0101, VF-35).
 */
public class LireCanalGestionnaire {

    private final CanalFournisseurLecture canaux;
    private final FournisseursApprovisionnement fournisseurs;
    private final PorteeUtilisateur portee;

    public LireCanalGestionnaire(CanalFournisseurLecture canaux, FournisseursApprovisionnement fournisseurs, PorteeUtilisateur portee) {
        this.canaux = canaux;
        this.fournisseurs = fournisseurs;
        this.portee = portee;
    }

    public Optional<CanalVue> traiter(LireCanalRequete requete) {
        boolean concurrent = portee.fournisseurRattache().filter(rattache -> !rattache.equals(requete.fournisseur().valeur().toString()))
                .isPresent();
        if (concurrent) {
            return Optional.empty();
        }
        return fournisseurs.fournisseur(requete.locataire(), requete.fournisseur())
                .map(trouve -> canaux.canal(requete.locataire(), requete.fournisseur()).orElse(CanalVue.JAMAIS_REGLE));
    }
}
