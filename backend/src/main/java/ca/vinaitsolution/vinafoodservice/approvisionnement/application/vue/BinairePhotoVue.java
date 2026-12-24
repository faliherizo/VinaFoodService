package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;

import java.util.Objects;
import java.util.UUID;

/** Binaire d'une photo de non-conformité, désigné (VF-91) : tenant, réception, photo et type de média. */
public record BinairePhotoVue(UUID locataire, UUID reception, UUID id, String typeMedia) {

    public BinairePhotoVue {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(reception, "reception");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(typeMedia, "typeMedia");
    }

    public static BinairePhotoVue de(PhotoNonConformite photo) {
        return new BinairePhotoVue(photo.locataire().valeur(), photo.reception().valeur(), photo.id().valeur(),
                photo.fichier().format().typeMedia());
    }
}
