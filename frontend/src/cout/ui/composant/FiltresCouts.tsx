import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { FiltresCout, Reference, Site } from "../../domaine/modele/Cout";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly filtres: FiltresCout;
  readonly sites: readonly Site[];
  readonly typesPlat: readonly Reference[];
  readonly onChanger: (filtres: FiltresCout) => void;
  readonly onRecalculer: () => void;
}

/** Site, date des prix en vigueur (vide : aujourd'hui) et type de plat ; « Recalculer » relit les prix et les contrats. */
export function FiltresCouts({ filtres, sites, typesPlat, onChanger, onRecalculer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  return (
    <div className="filtres">
      <div className="champ">
        <label htmlFor={`${id}-site`}>{t("cout.filtre.site")}</label>
        <select id={`${id}-site`} value={filtres.siteId} onChange={(evenement) => onChanger({ ...filtres, siteId: evenement.currentTarget.value })}>
          <option value="">{t("cout.filtre.choisirSite")}</option>
          {sites.map((site) => <option key={site.id} value={site.id}>{`${site.code} — ${site.nom}`}</option>)}
        </select>
      </div>
      <div className="champ">
        <label htmlFor={`${id}-date`}>{t("cout.filtre.date")}</label>
        <p id={`${id}-aide`}>{t("cout.filtre.aideDate")}</p>
        <input id={`${id}-date`} type="date" value={filtres.date} aria-describedby={`${id}-aide`}
          onChange={(evenement) => onChanger({ ...filtres, date: evenement.currentTarget.value })} />
      </div>
      <div className="champ">
        <label htmlFor={`${id}-type`}>{t("cout.filtre.typePlat")}</label>
        <select id={`${id}-type`} value={filtres.typePlatId}
          onChange={(evenement) => onChanger({ ...filtres, typePlatId: evenement.currentTarget.value })}>
          <option value="">{t("cout.filtre.tousLesTypes")}</option>
          {typesPlat.map((type) => <option key={type.id} value={type.id}>{libelleReference(typesPlat, type.id, i18n.language)}</option>)}
        </select>
      </div>
      <div className="actions">
        <button type="button" onClick={onRecalculer} disabled={filtres.siteId === ""}>{t("cout.recalculer")}</button>
      </div>
    </div>
  );
}
