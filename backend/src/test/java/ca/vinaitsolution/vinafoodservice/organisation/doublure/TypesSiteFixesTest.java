package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesSitePublies;

import java.util.List;
import java.util.Map;

class TypesSiteFixesTest implements TypesSitePubliesContrat {

    @Override
    public TypesSitePublies typesSite() {
        return new TypesSiteFixes(Map.of(AVEC_DESIGNATION, List.of(CAMP_ELOIGNE, CAFETERIA_RETIREE)));
    }
}
