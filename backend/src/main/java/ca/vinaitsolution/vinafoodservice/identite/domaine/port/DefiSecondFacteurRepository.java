package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;

import java.time.Instant;
import java.util.Optional;

/** Défis du second facteur en cours, par empreinte (ADR 0045). */
public interface DefiSecondFacteurRepository {

    /** Ajoute le défi, ou remplace celui de même empreinte (nombre d'essais). */
    void enregistrer(DefiSecondFacteur defi);

    /** Défi relu verrouillé : deux codes concurrents ne dépassent jamais le nombre d'essais. */
    Optional<DefiSecondFacteur> chargerPourModification(LocataireId locataire, String empreinte);

    /** Consomme le défi (une seule session par défi). */
    void supprimer(LocataireId locataire, String empreinte);

    /**
     * Retire au plus {@code limite} défis du tenant expirés avant {@code avant} ou épuisés (5 essais) : un défi qui ne peut plus servir
     * ne reste pas en base (purge planifiée, ADR 0045).
     *
     * @return le nombre de défis retirés
     */
    int supprimerEchus(LocataireId locataire, Instant avant, int limite);
}
