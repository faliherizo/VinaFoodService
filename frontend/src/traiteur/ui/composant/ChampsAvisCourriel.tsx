import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ChampTraiteur } from "./ChampTraiteur";

interface Proprietes {
  readonly erreur: unknown;
  /** Adresse déjà donnée pour cette demande ; vide pour une nouvelle demande. */
  readonly courrielInitial: string;
}

/**
 * Avis par courriel (ADR 0171) : adresse facultative et consentement explicite, chacun relié à son erreur (WCAG 3.3.1). Le
 * consentement est décoché au départ : le résident le donne à chaque envoi.
 */
export function ChampsAvisCourriel({ erreur, courrielInitial }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("consentementAvis") : undefined;
  const descriptions = [`${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <fieldset className="champ-formulaire">
      <legend>{t("traiteur.avis.titre")}</legend>
      <ChampTraiteur libelle={t("traiteur.avis.courriel")} nom="courrielAvis" type="email" aide={t("traiteur.avis.aideCourriel")}
        valeurInitiale={courrielInitial} erreur={erreur} />
      <div className="champ">
        <label className="case">
          <input type="checkbox" name="consentementAvis" aria-invalid={code !== undefined} aria-describedby={descriptions} />
          {t("traiteur.avis.consentement")}
        </label>
        <p id={`${id}-aide`}>{t("traiteur.avis.aideConsentement")}</p>
        {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      </div>
    </fieldset>
  );
}
