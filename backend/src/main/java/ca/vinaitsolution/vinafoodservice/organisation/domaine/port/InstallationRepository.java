package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

import java.util.Optional;

public interface InstallationRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans le tenant */
    void ajouter(Installation installation);

    /**
     * Enregistre le nom, l'implantation, la fermeture et la révision du site si sa version enregistrée est encore
     * {@code versionLue} (verrou optimiste, ADR 0040) ; le code et le type ne sont jamais réécrits.
     *
     * @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable si le tenant n'a pas ce site
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre écriture l'a précédée,
     *                                                                                    avec la révision enregistrée
     */
    void mettreAJour(Installation installation, VersionAgregat versionLue);

    Optional<Installation> charger(LocataireId locataire, InstallationId id);
}
