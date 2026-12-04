package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;

import java.util.Set;
import java.util.UUID;

/** Organisations partenaires du tenant (module organisation), pour l'appartenance et la portée d'un utilisateur (ADR 0101). */
public interface OrganisationsPartenaires {

    boolean existe(LocataireId locataire, OrganisationPartenaireId organisation);

    /** Sites desservis aujourd'hui ; vide pour un fournisseur ou une organisation inconnue (échec fermé). */
    Set<UUID> sitesDesservis(LocataireId locataire, OrganisationPartenaireId organisation);

    /** L'organisation est-elle un fournisseur du tenant (ADR 0139) ? Faux pour une organisation inconnue. */
    boolean estFournisseur(LocataireId locataire, OrganisationPartenaireId organisation);
}
