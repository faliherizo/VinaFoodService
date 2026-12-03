package ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.NouveauTypeIdentifiantDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.TypeIdentifiantReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Conversion de structure DTO ⇄ commande/vue ; aucune règle métier ici. */
public final class TypeIdentifiantMappeur {

    private TypeIdentifiantMappeur() {
    }

    public static CreerTypeIdentifiantCommande commande(LocataireId locataire, NouveauTypeIdentifiantDemande demande) {
        return new CreerTypeIdentifiantCommande(locataire, demande.code(),
                Objects.requireNonNullElse(demande.libelles(), Map.of()), demande.portee(),
                demande.algorithmeValidation(), Optional.ofNullable(demande.parametreValidation()),
                demande.sensibilite(), Optional.ofNullable(demande.caracteresVisibles()),
                Boolean.TRUE.equals(demande.estUnique()), Boolean.TRUE.equals(demande.exigeMotifDemasquage()));
    }

    public static TypeIdentifiantReponse reponse(TypeIdentifiantVue vue) {
        return new TypeIdentifiantReponse(vue.id(), vue.code(), vue.libelles(), vue.portee(),
                vue.algorithmeValidation(), vue.parametreValidation().orElse(null), vue.sensibilite(),
                vue.caracteresVisibles(), vue.estUnique(), vue.exigeMotifDemasquage(), vue.estActif(),
                vue.justificationActivation().orElse(null));
    }
}
