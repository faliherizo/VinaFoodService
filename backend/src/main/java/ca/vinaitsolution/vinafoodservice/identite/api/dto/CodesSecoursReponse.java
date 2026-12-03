package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;

/** Codes de secours à usage unique, rendus une seule fois. */
public record CodesSecoursReponse(List<String> codesSecours) {

    @Override
    public String toString() {
        return "CodesSecoursReponse[***]";
    }
}
