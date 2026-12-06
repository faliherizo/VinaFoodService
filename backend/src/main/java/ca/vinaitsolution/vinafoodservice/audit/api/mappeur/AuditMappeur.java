package ca.vinaitsolution.vinafoodservice.audit.api.mappeur;

import ca.vinaitsolution.vinafoodservice.audit.api.dto.EcartReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.EntreeJournalReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.TraceSaisieReponse;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TraceSaisieVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.VerificationChaineReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.VersionJournalReponse;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.FichierJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VersionJournalVue;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/** Vues du journal ⇄ DTO de l'API (MT-05) ; export en pièce jointe. */
public final class AuditMappeur {

    private AuditMappeur() {
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static EntreeJournalReponse entree(EntreeJournalVue vue) {
        return new EntreeJournalReponse(vue.rang(), vue.horodatage(), vue.acteur(), vue.domaine(), vue.objet(), vue.version(),
                vue.contenu(), vue.chainage().precedente(), vue.chainage().empreinte());
    }

    public static TraceSaisieReponse trace(TraceSaisieVue vue) {
        TraceSaisie trace = vue.trace();
        return new TraceSaisieReponse(trace.id(), trace.nature(), trace.repere().objet(), trace.repere().site().orElse(null),
                trace.repere().jour().orElse(null), trace.valeur().orElse(null), trace.contenu(), trace.signature().le(),
                new TraceSaisieReponse.AuteurSaisieReponse(vue.nomAuteur().orElse(null), vue.rolesAuteur()));
    }

    public static <T, R> PageReponse<R> page(Page<T> page, Function<T, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static VersionJournalReponse version(VersionJournalVue vue) {
        return new VersionJournalReponse(entree(vue.entree()), vue.ecarts().stream().map(ecart -> new EcartReponse(ecart.chemin(),
                ecart.nature(), ecart.avant().orElse(null), ecart.apres().orElse(null))).toList());
    }

    public static VerificationChaineReponse verification(VerificationChaineVue vue) {
        return new VerificationChaineReponse(vue.estIntegre(), vue.entrees(), vue.premierRangAltere().orElse(null));
    }

    /** Fichier en pièce jointe : nom de la période, extension du format. */
    public static ResponseEntity<byte[]> fichier(FichierJournalVue fichier) {
        String extension = fichier.format().toLowerCase(Locale.ROOT);
        MediaType type = switch (extension) {
            case "json" -> MediaType.APPLICATION_JSON;
            case "zip" -> MediaType.parseMediaType("application/zip");
            default -> MediaType.parseMediaType("text/csv;charset=UTF-8");
        };
        return ResponseEntity.ok().contentType(type).header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(fichier.nom() + "." + extension, StandardCharsets.UTF_8).build().toString()).body(fichier.contenu());
    }
}
