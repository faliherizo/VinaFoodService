package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Connecteurs des fournisseurs du tenant et leur santé (VF-28). Le réglage est versionné (ADR 0040) ; la santé est tenue par les échanges,
 * hors de la version, pour qu'un tirage planifié ne contrarie jamais le réglage d'un administrateur.
 */
public interface ConnecteurRepository {

    /** Vide si aucun connecteur n'a été réglé pour ce fournisseur dans ce tenant. */
    Optional<Connecteur> charger(LocataireId locataire, FournisseurId fournisseur);

    /**
     * Crée (version lue 0) ou remplace le réglage.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue n'est plus la version
     *                                                                                            courante
     */
    void enregistrer(Connecteur connecteur, VersionAgregat versionLue);

    /** Santé du connecteur ; {@link SanteConnecteur#NEUVE} s'il n'a jamais échangé. */
    SanteConnecteur sante(LocataireId locataire, FournisseurId fournisseur);

    void noterSante(LocataireId locataire, FournisseurId fournisseur, SanteConnecteur sante);

    /**
     * Réserve au plus {@code limite} connecteurs actifs dont le tirage planifié des prix est échu : leur prochain tirage est repoussé de
     * {@code bail}, pour qu'une seconde instance ne les tire pas en même temps ; un tirage réussi ou échoué le reprogramme ensuite.
     */
    List<Connecteur> reserverTirages(LocataireId locataire, Instant maintenant, Duration bail, int limite);
}
