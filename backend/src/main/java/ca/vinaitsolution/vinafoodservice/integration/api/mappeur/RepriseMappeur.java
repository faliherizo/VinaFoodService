package ca.vinaitsolution.vinafoodservice.integration.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LigneLotRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LotRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.TypeRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.LotRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/** Traduction des vues de la reprise en réponses de l'API. */
public final class RepriseMappeur {

    private RepriseMappeur() {
    }

    /** Langue des gabarits et des rapports : en-CA pour l'anglais, fr-CA (référence) sinon. */
    public static String langue(Locale locale) {
        return Locale.ENGLISH.getLanguage().equals(locale.getLanguage()) ? "en-CA" : "fr-CA";
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static <V, R> PageReponse<R> page(Page<V> page, Function<V, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    /** Lot relu après une commande ou pour sa fiche. @throws LotRepriseIntrouvable s'il est inconnu ou d'un autre tenant */
    public static LotRepriseReponse lu(LireLotGestionnaire lecture, LocataireId locataire, LotRepriseId lot) {
        return lecture.traiter(new LireLotRequete(locataire, lot)).map(RepriseMappeur::lot).orElseThrow(LotRepriseIntrouvable::new);
    }

    /** Réponse portant le lot et sa version en {@code ETag}, à renvoyer en {@code If-Match} pour l'appliquer. */
    public static ResponseEntity<LotRepriseReponse> avecVersion(ResponseEntity.BodyBuilder reponse, LotRepriseReponse lot) {
        return reponse.eTag(VersionTraducteur.etiquette(new VersionAgregat(lot.version()))).body(lot);
    }

    /** Fichier à télécharger : type de média et nom en pièce jointe. */
    public static ResponseEntity<byte[]> fichier(FichierRepriseVue fichier) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(fichier.typeMedia()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fichier.nomFichier()).build().toString())
                .body(fichier.contenu());
    }

    public static LotRepriseReponse lot(LotRepriseVue lot) {
        return new LotRepriseReponse(lot.id(), lot.numero(), lot.type(), lot.activer(), lot.dateOuverture().orElse(null), lot.etat(),
                new LotRepriseReponse.CompteursLotRepriseReponse(lot.compteurs().lignes(), lot.compteurs().aAppliquer(),
                        lot.compteurs().inchangees(), lot.compteurs().appliquees(), lot.compteurs().rejetees()),
                lot.instants().deposeLe(), lot.instants().appliqueLe().orElse(null), lot.instants().applications(), lot.version());
    }

    public static LigneLotRepriseReponse ligne(LigneLotVue ligne) {
        return new LigneLotRepriseReponse(ligne.numero(), ligne.statut(), ligne.cle(), ligne.erreurs().stream()
                .map(erreur -> new LigneLotRepriseReponse.ErreurLigneLotRepriseReponse(erreur.colonne().orElse(null), erreur.code()))
                .toList());
    }

    public static TypeRepriseReponse type(GabaritRepriseVue gabarit) {
        return new TypeRepriseReponse(gabarit.type(), gabarit.colonnes().stream().map(colonne ->
                new TypeRepriseReponse.ColonneGabaritRepriseReponse(colonne.nomFr(), colonne.nomEn(), colonne.estObligatoire())).toList(),
                gabarit.cleNaturelle(), gabarit.estDate());
    }
}
