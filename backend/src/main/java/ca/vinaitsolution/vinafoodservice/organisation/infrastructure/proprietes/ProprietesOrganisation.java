package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.proprietes;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Réglages de la structure : fuseau horaire attribué à un site créé sans fuseau (VF-01a, CA-2). Un fuseau invalide empêche le
 * démarrage plutôt que de créer des sites mal situés.
 */
@ConfigurationProperties("vinafood.organisation")
public record ProprietesOrganisation(String fuseauParDefaut) {

    public ProprietesOrganisation {
        fuseauParDefaut = new FuseauHoraire(fuseauParDefaut).valeur();
    }

    public FuseauHoraire fuseau() {
        return new FuseauHoraire(fuseauParDefaut);
    }
}
