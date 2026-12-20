package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.RetirerProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;

import java.util.Objects;

/**
 * Retire un profil du tableau de bord (VF-52) : ses rôles retrouvent la composition par défaut du tenant. Consigné au journal de
 * configuration.
 */
public class RetirerProfilCompositionGestionnaire {

    private final ProfilsCompositionRepository profils;

    public RetirerProfilCompositionGestionnaire(ProfilsCompositionRepository profils) {
        this.profils = Objects.requireNonNull(profils, "profils");
    }

    /** @throws ProfilCompositionIntrouvable profil inconnu ou d'un autre tenant (404) */
    @ModificationConfiguration(domaine = "configuration.tableau-de-bord-profil.retirer", objet = "profil")
    public void traiter(RetirerProfilCompositionCommande commande) {
        profils.charger(commande.locataire(), commande.profil()).orElseThrow(ProfilCompositionIntrouvable::new);
        profils.retirer(commande.locataire(), commande.profil());
    }
}
