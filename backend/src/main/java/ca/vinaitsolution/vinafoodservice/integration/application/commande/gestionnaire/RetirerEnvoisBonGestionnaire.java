package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.RetirerEnvoisBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;

import java.util.Optional;

/**
 * Retrait des envois de bons dépassés (VF-92, EF-37 ; ADR 0206) : un avenant remplace les bons précédents, une annulation les retire
 * tous ; ceux qui n'ont pas reçu d'accusé ne partent plus (au plus un envoi par bon, 100 bons par commande).
 */
public class RetirerEnvoisBonGestionnaire {

    private final EnvoiBonRepository envois;

    public RetirerEnvoisBonGestionnaire(EnvoiBonRepository envois) {
        this.envois = envois;
    }

    /** Nombre d'envois retirés. */
    public int traiter(RetirerEnvoisBonCommande commande) {
        int retires = 0;
        for (int avenant = 0; avenant < commande.bons().jusqua(); avenant++) {
            Optional<EnvoiBon> retire = envois.charger(commande.locataire(), new ReferenceBon(commande.bons().commande(), avenant))
                    .flatMap(EnvoiBon::retirer);
            if (retire.isPresent()) {
                envois.enregistrer(retire.get());
                retires++;
            }
        }
        return retires;
    }
}
