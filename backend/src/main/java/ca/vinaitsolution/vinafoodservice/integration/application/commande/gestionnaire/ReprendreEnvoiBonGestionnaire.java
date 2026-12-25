package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;

import java.util.Optional;

/**
 * Reprend l'envoi d'un bon à la demande de l'approvisionnement (« Renvoyer », VF-92, EF-37 ; ADR 0206), dans sa transaction : l'envoi
 * abandonné repart pour un cycle d'essais ; un bon jamais programmé l'est (si le connecteur envoie les bons) ; un envoi en attente ou
 * réussi n'est pas touché.
 */
public class ReprendreEnvoiBonGestionnaire {

    private final EnvoiBonRepository envois;
    private final ProgrammerEnvoiBonGestionnaire programmation;
    private final Horloge horloge;

    public ReprendreEnvoiBonGestionnaire(EnvoiBonRepository envois, ProgrammerEnvoiBonGestionnaire programmation, Horloge horloge) {
        this.envois = envois;
        this.programmation = programmation;
        this.horloge = horloge;
    }

    /** Vrai si un envoi repart ou est programmé. */
    public boolean traiter(ProgrammerEnvoiBonCommande commande) {
        Optional<EnvoiBon> envoi = envois.charger(commande.locataire(), new ReferenceBon(commande.bon().commande(), commande.bon().avenant()));
        if (envoi.isEmpty()) {
            return programmation.traiter(commande);
        }
        if (!envoi.get().estAbandonne()) {
            return false;
        }
        envois.enregistrer(envoi.get().relancer(horloge.maintenant()));
        return true;
    }
}
