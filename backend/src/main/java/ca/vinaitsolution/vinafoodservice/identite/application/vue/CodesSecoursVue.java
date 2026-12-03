package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.List;

/** Codes de secours à usage unique, rendus une seule fois à l'activation du second facteur. */
public record CodesSecoursVue(List<String> codes) {

    public CodesSecoursVue {
        codes = List.copyOf(codes);
    }

    @Override
    public String toString() {
        return "CodesSecoursVue[" + codes.size() + " codes]";
    }
}
