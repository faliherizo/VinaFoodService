package ca.vinaitsolution.vinafoodservice.identite.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeMembresGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Les membres d'un groupe provisionné sont des comptes provisionnés du tenant : un identifiant inconnu est refusé (400). Une liste
 * qui dépasse la borne du groupe est refusée avant toute lecture de la base : sa taille seule suffit à la juger.
 */
public class MembresProvisionnes {

    public static final String CHAMP = "members";
    public static final String INCONNU = "identite.scim.membre-inconnu";

    private final CompteProvisionneRepository comptes;

    public MembresProvisionnes(CompteProvisionneRepository comptes) {
        this.comptes = Objects.requireNonNull(comptes, "comptes");
    }

    public Set<UtilisateurId> verifier(LocataireId locataire, Collection<UUID> identifiants) {
        if (identifiants.size() > GroupeProvisionne.MEMBRES_MAXIMUM) {
            throw new TropDeMembresGroupe();
        }
        Set<UtilisateurId> membres = identifiants.stream().map(UtilisateurId::new).collect(Collectors.toUnmodifiableSet());
        if (membres.isEmpty()) {
            return membres;
        }
        if (!comptes.provisionnesParmi(locataire, membres).containsAll(membres)) {
            throw ValidationEchouee.surLeChamp(CHAMP, INCONNU);
        }
        return membres;
    }
}
