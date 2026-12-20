package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;

import java.util.Optional;

/** Profil OData du connecteur comptable du tenant (VF-47, ADR 0175) ; vide : jamais enregistré, le profil par défaut s'applique. */
public interface ProfilODataRepository {

    Optional<ProfilOData> charger(LocataireId locataire);

    /**
     * Enregistre le profil sur la version lue (0 : premier enregistrement).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version a changé
     */
    void enregistrer(ProfilOData profil, VersionAgregat versionLue);
}
