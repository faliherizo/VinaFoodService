package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.util.Set;

/** Portées fixes de la tarification pour les essais des gestionnaires. */
public final class PorteeTarificationFixe {

    private PorteeTarificationFixe() {
    }

    /** Tout le tenant pour cette permission ; refus pour les autres. */
    public static PorteeTarification ouverteA(PermissionTarification ouverte) {
        return permission -> perimetre(permission == ouverte, new PerimetreTarification.ToutLeTenant());
    }

    /** Refus pour cette permission ; tout le tenant pour les autres. */
    public static PorteeTarification fermeeA(PermissionTarification fermee) {
        return permission -> perimetre(permission != fermee, new PerimetreTarification.ToutLeTenant());
    }

    /** Le fournisseur rattaché, pour toute permission. */
    public static PorteeTarification duFournisseur(FournisseurId fournisseur) {
        return permission -> new PerimetreTarification.DuFournisseur(fournisseur);
    }

    /** Ces sites, pour toute permission. */
    public static PorteeTarification desSites(Set<SiteId> sites) {
        return permission -> new PerimetreTarification.DesSites(sites);
    }

    private static PerimetreTarification perimetre(boolean ouverte, PerimetreTarification perimetre) {
        if (!ouverte) {
            throw new TarificationHorsPortee();
        }
        return perimetre;
    }
}
