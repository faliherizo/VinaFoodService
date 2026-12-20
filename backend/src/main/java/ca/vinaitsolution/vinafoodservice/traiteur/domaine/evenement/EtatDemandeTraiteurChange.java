package ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une autre personne que le demandeur a fait passer une demande de traiteur à un nouvel état (ADR 0171) : acceptée, refusée,
 * précision demandée ou servie. L'adresse est celle que le résident a consentie pour cette demande, vide sinon ; ni le contenu de la
 * demande ni le message du chef n'y figurent. Types du JDK seulement.
 */
public record EtatDemandeTraiteurChange(LocataireId locataire, UUID demandeId, String etat, Optional<String> courriel)
        implements EvenementDomaine {

    public EtatDemandeTraiteurChange {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeId, "demandeId");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(courriel, "courriel");
    }
}
