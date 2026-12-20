package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Périmètre du contrôle des prix lu dans les permissions effectives de la requête (ADR 0101, 0107, 0139) : tout le tenant ; sinon le
 * fournisseur rattaché (résolu en base, jamais lu du jeton) ; sinon les sites où la permission vaut ; sinon refus (échec fermé).
 */
public record PorteeControle(PorteeUtilisateur portee) {

    /** La permission est-elle détenue, quelle qu'en soit la portée ? */
    public boolean detient(PermissionControlePrix permission) {
        return portee.detient(permission.code());
    }

    /** @throws ControleHorsPortee si la permission ne vaut ni sur le tenant, ni pour un fournisseur rattaché, ni sur un site */
    public PerimetreControle perimetre(PermissionControlePrix permission) {
        if (!portee.detient(permission.code())) {
            throw new ControleHorsPortee();
        }
        Optional<Set<UUID>> installations = portee.installationsAutorisees(permission.code());
        if (installations.isEmpty()) {
            return new PerimetreControle.ToutLeTenant();
        }
        Optional<String> fournisseur = portee.fournisseurRattache();
        if (fournisseur.isPresent()) {
            return new PerimetreControle.DuFournisseur(new FournisseurId(UUID.fromString(fournisseur.get())));
        }
        if (installations.get().isEmpty()) {
            throw new ControleHorsPortee();
        }
        return new PerimetreControle.DesSites(installations.get().stream().map(SiteId::new).collect(Collectors.toSet()));
    }
}
