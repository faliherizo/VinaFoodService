import i18next, { type i18n } from "i18next";
import { initReactI18next } from "react-i18next";
import enCA from "../ressources/en-CA.json";
import frCA from "../ressources/fr-CA.json";

export const LANGUE_REFERENCE = "fr-CA";

/** Instance i18n : français canadien de référence, anglais activable ; aucun libellé en dur dans les composants. */
export function creerI18n(langue: string = LANGUE_REFERENCE): i18n {
  const instance = i18next.createInstance();
  void instance.use(initReactI18next).init({
    lng: langue,
    fallbackLng: LANGUE_REFERENCE,
    resources: { "fr-CA": { translation: frCA }, "en-CA": { translation: enCA } },
    interpolation: { escapeValue: false },
    initAsync: false,
  });
  return instance;
}
