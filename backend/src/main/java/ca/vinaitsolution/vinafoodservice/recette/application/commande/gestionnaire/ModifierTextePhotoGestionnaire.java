package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierTextePhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;

/** Remplace le texte de remplacement d'une photographie, sur la version lue (ADR 0040). */
public class ModifierTextePhotoGestionnaire extends EditionRecetteGestionnaire {

    private final AlbumPhotosRepository albums;

    public ModifierTextePhotoGestionnaire(Services services, AlbumPhotosRepository albums) {
        super(services);
        this.albums = albums;
    }

    @ModificationConfiguration(domaine = "recette.photo.modifier", objet = "photo")
    public VersionAgregat traiter(ModifierTextePhotoCommande commande) {
        exigerPortee(PermissionRecette.ECRIRE);
        PhotoRecette courante = albums.album(commande.locataire(), commande.recette()).photo(commande.photo());
        TexteRemplacement texte = new TexteRemplacement(commande.texteRemplacement().orElse(null));
        PhotoRecette modifiee = courante.modifierTexte(texte, modification(commande.versionLue(), commande.auteur()));
        albums.mettreAJour(modifiee, commande.versionLue());
        return modifiee.revision().version();
    }
}
