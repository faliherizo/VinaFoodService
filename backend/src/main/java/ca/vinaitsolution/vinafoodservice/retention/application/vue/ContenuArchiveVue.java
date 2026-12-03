package ca.vinaitsolution.vinafoodservice.retention.application.vue;

/** Document de l'archive et son contenu JSON (renseignements de santé possibles) ; jamais journalisé, absent de {@code toString}. */
public record ContenuArchiveVue(DocumentArchiveVue document, String contenu) {

    @Override
    public String toString() {
        return "ContenuArchiveVue[" + document.id() + ", contenu=***]";
    }
}
