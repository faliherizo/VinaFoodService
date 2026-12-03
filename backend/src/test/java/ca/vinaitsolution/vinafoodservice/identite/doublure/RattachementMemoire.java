package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.InvitationRattachement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.IdentiteDejaRattachee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des ports de rattachement ; mêmes garanties que les adaptateurs (suite de contrat). */
public final class RattachementMemoire implements IdentiteExterneRepository, InvitationRepository {

    private final Map<List<Object>, IdentiteExterne> identites = new HashMap<>();
    private final Map<List<Object>, InvitationRattachement> invitations = new HashMap<>();

    @Override
    public void ajouter(IdentiteExterne identite) {
        if (parReference(identite.locataire(), identite.reference()).isPresent()) {
            throw new IdentiteDejaRattachee();
        }
        identites.put(List.of(identite.locataire(), identite.id()), identite);
    }

    @Override
    public void retirer(IdentiteExterne identite) {
        identites.remove(List.of(identite.locataire(), identite.id()));
    }

    @Override
    public Optional<IdentiteExterne> charger(LocataireId locataire, IdentiteExterneId id) {
        return Optional.ofNullable(identites.get(List.of(locataire, id)));
    }

    @Override
    public Optional<IdentiteExterne> parReference(LocataireId locataire, ReferenceExterne reference) {
        return identites.values().stream().filter(identite -> identite.locataire().equals(locataire)
                && identite.reference().equals(reference)).findFirst();
    }

    @Override
    public void ajouter(InvitationRattachement invitation) {
        invitations.values().removeIf(existante -> existante.locataire().equals(invitation.locataire())
                && existante.utilisateur().equals(invitation.utilisateur()));
        invitations.put(List.of(invitation.locataire(), invitation.empreinte()), invitation);
    }

    @Override
    public Optional<InvitationRattachement> parEmpreinte(LocataireId locataire, String empreinte) {
        return Optional.ofNullable(invitations.get(List.of(locataire, empreinte)));
    }

    @Override
    public boolean consommer(InvitationRattachement invitation) {
        return invitations.remove(List.of(invitation.locataire(), invitation.empreinte())) != null;
    }
}
