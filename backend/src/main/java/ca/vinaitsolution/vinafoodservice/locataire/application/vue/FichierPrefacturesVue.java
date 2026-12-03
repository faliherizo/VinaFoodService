package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

/** Export des préfactures validées d'une période (MT-10 c, règle 5) : nom sans renseignement personnel, format, octets. */
public record FichierPrefacturesVue(String nom, String format, byte[] contenu) {

    public FichierPrefacturesVue {
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }
}
