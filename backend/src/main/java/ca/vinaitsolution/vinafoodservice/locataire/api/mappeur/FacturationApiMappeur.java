package ca.vinaitsolution.vinafoodservice.locataire.api.mappeur;

import ca.vinaitsolution.vinafoodservice.locataire.api.dto.PrefactureReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.TaxeDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.TaxeReponse;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerTaxeCommande.ContenuTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.FichierPrefacturesVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Taxes et préfactures : demandes → commandes, vues → réponses, fichier exporté (MT-10 c). */
public final class FacturationApiMappeur {

    private static final Map<String, String> TYPES = Map.of("csv", "text/csv;charset=UTF-8",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private FacturationApiMappeur() {
    }

    public static ContenuTaxe contenu(TaxeDemande demande) {
        return new ContenuTaxe(demande.libelle(), demande.taux(), demande.ordre(), demande.estActive());
    }

    public static TaxeReponse reponse(TaxeVue vue) {
        return new TaxeReponse(vue.id(), vue.code(), vue.libelle(), vue.taux(), vue.ordre(), vue.estActive());
    }

    public static PrefactureReponse reponse(PrefactureVue vue) {
        return new PrefactureReponse(vue.id(), vue.periode(), vue.tenant().id(), vue.tenant().code(), vue.tenant().nom(),
                vue.lignes().stream().map(ligne -> new PrefactureReponse.Ligne(ligne.type(), ligne.reference(), ligne.quantite(),
                        ligne.prixUnitaire(), ligne.montant())).toList(),
                vue.taxes().stream().map(taxe -> new PrefactureReponse.Taxe(taxe.code(), taxe.libelle(), taxe.taux(), taxe.montant())).toList(),
                vue.totaux().sousTotal(), vue.totaux().total(), vue.validation().map(PrefactureVue.ValidationVue::par).orElse(null),
                vue.validation().map(PrefactureVue.ValidationVue::le).orElse(null));
    }

    /** Fichier en pièce jointe, nommé d'après la période seulement. */
    public static ResponseEntity<byte[]> fichier(FichierPrefacturesVue fichier) {
        String nom = fichier.nom() + "." + fichier.format();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(TYPES.get(fichier.format())))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nom, StandardCharsets.UTF_8).build().toString())
                .body(fichier.contenu());
    }
}
