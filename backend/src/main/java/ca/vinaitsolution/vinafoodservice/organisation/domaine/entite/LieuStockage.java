package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;

import java.util.Objects;
import java.util.Optional;

/** Lieu de stockage d'un site (réserve sèche, chambre froide, congélateur…) ; ouvert seulement par {@link Installation#ouvrirLieuStockage}. */
public record LieuStockage(LieuStockageId id, LocataireId locataire, InstallationId installation, Description description,
                           Optional<TypeLieuId> type) {

    public LieuStockage {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(type, "type");
    }
}
