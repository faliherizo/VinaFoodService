package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DetailPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.EntetePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LignePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LigneTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Taux;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeAppliquee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TenantFacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TypeLigne;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ValidationPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.PrefactureJpa;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Préfacture ↔ enregistrement JPA (lignes et taxes en JSON) ↔ vue. */
public final class PrefactureMappeur {

    private static final TypeReference<List<LigneJson>> LIGNES = new TypeReference<>() {
    };
    private static final TypeReference<List<TaxeJson>> TAXES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public PrefactureMappeur(JsonMapper json) {
        this.json = json;
    }

    public PrefactureJpa enregistrement(Prefacture prefacture) {
        DetailPrefacture detail = prefacture.detail();
        TenantFacture tenant = prefacture.tenant();
        Optional<ValidationPrefacture> validation = prefacture.validation();
        return new PrefactureJpa(prefacture.id().valeur(), new PrefactureJpa.Entete(prefacture.periode().valeur(), tenant.id(), tenant.code(),
                tenant.nom()), new PrefactureJpa.Detail(json.writeValueAsString(detail.lignes().stream().map(LigneJson::de).toList()),
                json.writeValueAsString(detail.taxes().stream().map(TaxeJson::de).toList()), detail.sousTotal().valeur(),
                detail.total().valeur()), new PrefactureJpa.Validation(validation.map(ValidationPrefacture::par).orElse(null),
                validation.map(ValidationPrefacture::le).orElse(null)));
    }

    public Prefacture prefacture(PrefactureJpa jpa) {
        PrefactureJpa.Entete entete = jpa.entete();
        PrefactureJpa.Validation validation = jpa.validation();
        return new Prefacture(new EntetePrefacture(new PrefactureId(jpa.prefactureId()), Periode.saisie(entete.periode()),
                new TenantFacture(entete.locataire(), entete.code(), entete.nom())), detail(jpa.detail()),
                Optional.ofNullable(validation.par()).map(par -> new ValidationPrefacture(par, validation.le())));
    }

    public PrefactureVue vue(PrefactureJpa jpa) {
        PrefactureJpa.Entete entete = jpa.entete();
        PrefactureJpa.Detail detail = jpa.detail();
        PrefactureJpa.Validation validation = jpa.validation();
        return new PrefactureVue(jpa.prefactureId(), entete.periode(), new PrefactureVue.TenantVue(entete.locataire(), entete.code(),
                entete.nom()), json.readValue(detail.lignes(), LIGNES).stream().map(ligne -> new PrefactureVue.LigneVue(ligne.type(),
                ligne.reference(), ligne.quantite(), ligne.prixUnitaire(), ligne.montant())).toList(),
                json.readValue(detail.taxes(), TAXES).stream().map(taxe -> new PrefactureVue.TaxeLigneVue(taxe.code(), taxe.libelle(),
                taxe.taux(), taxe.montant())).toList(), new PrefactureVue.Totaux(detail.sousTotal(), detail.total()),
                Optional.ofNullable(validation.par()).map(par -> new PrefactureVue.ValidationVue(par, validation.le())));
    }

    private DetailPrefacture detail(PrefactureJpa.Detail colonnes) {
        return new DetailPrefacture(json.readValue(colonnes.lignes(), LIGNES).stream().map(LigneJson::ligne).toList(),
                json.readValue(colonnes.taxes(), TAXES).stream().map(TaxeJson::taxe).toList());
    }

    /** Ligne stockée en JSON. */
    public record LigneJson(String type, String reference, long quantite, BigDecimal prixUnitaire, BigDecimal montant) {

        public static LigneJson de(LignePrefacture ligne) {
            return new LigneJson(ligne.type().name(), ligne.reference(), ligne.quantite(), ligne.prixUnitaire().valeur(),
                    ligne.montant().valeur());
        }

        public LignePrefacture ligne() {
            return new LignePrefacture(TypeLigne.valueOf(type), reference, quantite, new Montant(prixUnitaire), new Montant(montant));
        }
    }

    /** Taxe stockée en JSON. */
    public record TaxeJson(String code, String libelle, BigDecimal taux, BigDecimal montant) {

        public static TaxeJson de(LigneTaxe taxe) {
            return new TaxeJson(taxe.taxe().code(), taxe.taxe().libelle(), taxe.taxe().taux().pourcentage(), taxe.montant().valeur());
        }

        public LigneTaxe taxe() {
            return new LigneTaxe(new TaxeAppliquee(code, libelle, new Taux(taux)), new Montant(montant));
        }
    }
}
