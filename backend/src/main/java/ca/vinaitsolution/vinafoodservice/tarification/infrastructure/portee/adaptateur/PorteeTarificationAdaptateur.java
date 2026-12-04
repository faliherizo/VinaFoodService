package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.portee.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Périmètre de la tarification lu dans les permissions effectives de la requête (ADR 0107, 0139) : tout le tenant ; sinon le
 * fournisseur rattaché (résolu en base, jamais lu du jeton) ; sinon les sites où la permission vaut ; sinon refus (échec fermé).
 */
@Component
public class PorteeTarificationAdaptateur implements PorteeTarification {

    private final PorteeUtilisateur portee;

    public PorteeTarificationAdaptateur(PorteeUtilisateur portee) {
        this.portee = portee;
    }

    @Override
    public PerimetreTarification perimetre(PermissionTarification permission) {
        if (!portee.detient(permission.code())) {
            throw new TarificationHorsPortee();
        }
        Optional<Set<UUID>> installations = portee.installationsAutorisees(permission.code());
        if (installations.isEmpty()) {
            return new PerimetreTarification.ToutLeTenant();
        }
        Optional<String> fournisseur = portee.fournisseurRattache();
        if (fournisseur.isPresent()) {
            return new PerimetreTarification.DuFournisseur(new FournisseurId(UUID.fromString(fournisseur.get())));
        }
        if (installations.get().isEmpty()) {
            throw new TarificationHorsPortee();
        }
        return new PerimetreTarification.DesSites(installations.get().stream().map(SiteId::new).collect(Collectors.toSet()));
    }
}
