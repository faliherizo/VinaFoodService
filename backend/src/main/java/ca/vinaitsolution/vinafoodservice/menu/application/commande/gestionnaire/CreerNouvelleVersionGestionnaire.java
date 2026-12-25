package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.CreerNouvelleVersionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Objects;

/**
 * Crée la nouvelle version d'un cycle approuvé (VF-90, EF-18, EF-27 ; ADR 0205) : un brouillon qui reprend sa composition et garde le
 * lien vers lui ; le cycle approuvé reste consultable et publié jusqu'à l'approbation de la nouvelle version. Un cycle n'a qu'une
 * nouvelle version (409, le dépôt le garantit contre deux créations simultanées).
 */
public class CreerNouvelleVersionGestionnaire {

    private final AccesCycle acces;
    private final Services services;

    /** Identifiants et horloge injectés. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge) {

        public Services {
            Objects.requireNonNull(generateur, "generateur");
            Objects.requireNonNull(horloge, "horloge");
        }
    }

    public CreerNouvelleVersionGestionnaire(AccesCycle acces, Services services) {
        this.acces = acces;
        this.services = services;
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable si le cycle est inconnu ou hors portée
     * @throws ca.vinaitsolution.vinafoodservice.menu.domaine.exception.TransitionInvalide si le cycle n'est pas approuvé
     * @throws ca.vinaitsolution.vinafoodservice.menu.domaine.exception.NouvelleVersionExistante s'il en a déjà une
     */
    public CycleId traiter(CreerNouvelleVersionCommande commande) {
        CycleMenus approuve = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.ECRIRE);
        CycleMenus nouvelle = approuve.nouvelleVersion(new CycleId(services.generateur().nouveau()),
                new Acte(commande.auteur(), services.horloge().maintenant()));
        acces.cycles().ajouter(nouvelle);
        return nouvelle.id();
    }
}
