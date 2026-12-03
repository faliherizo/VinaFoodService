package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ExportPrefactures;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ExporterPrefacturesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.FichierPrefacturesVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;

import java.util.List;
import java.util.Optional;

/** Export des seules préfactures validées d'une période, au format demandé (MT-10 c, règle 5). */
public class ExporterPrefacturesGestionnaire {

    static final String FORMAT_INVALIDE = "locataire.prefacture.format-invalide";

    private final PrefactureLecture lecture;
    private final List<ExportPrefactures> formats;

    public ExporterPrefacturesGestionnaire(PrefactureLecture lecture, List<ExportPrefactures> formats) {
        this.lecture = lecture;
        this.formats = List.copyOf(formats);
    }

    public Optional<FichierPrefacturesVue> traiter(ExporterPrefacturesRequete requete) {
        Periode periode = Periode.saisie(requete.periode());
        ExportPrefactures export = formats.stream().filter(format -> format.format().equals(requete.format())).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("format", FORMAT_INVALIDE));
        List<PrefactureVue> validees = lecture.parPeriode(periode).stream().filter(vue -> vue.validation().isPresent()).toList();
        return Optional.of(new FichierPrefacturesVue("prefactures-" + periode.valeur(), export.format(), export.produire(validees)));
    }
}
