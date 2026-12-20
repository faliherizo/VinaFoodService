package ca.vinaitsolution.vinafoodservice.configuration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

import java.util.List;
import java.util.Optional;

/** Profils du tableau de bord du tenant (VF-52), au plus {@value ProfilComposition#MAXIMUM} ; un rôle relève d'un seul profil. */
public interface ProfilsCompositionRepository {

    List<ProfilComposition> tous(LocataireId locataire);

    Optional<ProfilComposition> charger(LocataireId locataire, ProfilCompositionId profil);

    /** @throws ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionEnConflit nom ou rôle déjà pris */
    void ajouter(ProfilComposition profil);

    /**
     * Remplace le profil si sa version enregistrée est encore celle qui précède la sienne.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     * @throws ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionEnConflit nom ou rôle déjà pris
     */
    void remplacer(ProfilComposition profil);

    /** Retire le profil et ses rattachements ; rien s'il n'existe pas. */
    void retirer(LocataireId locataire, ProfilCompositionId profil);
}
