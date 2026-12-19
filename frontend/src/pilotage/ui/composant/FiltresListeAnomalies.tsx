import { useId } from "react";
import type { FiltresAnomalies } from "../../domaine/modele/Anomalie";
import type { SitePilotage } from "../../domaine/modele/Rapport";
import { ETATS_ANOMALIE, TYPES_ANOMALIE } from "../../domaine/regle/anomalies";
import type { FormatsAnomalies } from "./useFormatsAnomalies";

interface Proprietes {
  readonly filtres: FiltresAnomalies;
  readonly sites: readonly SitePilotage[];
  readonly formats: FormatsAnomalies;
  /** Ne porte que le filtre changé : la page le fusionne à l'adresse courante (deux choix rapides ne s'écrasent pas). */
  readonly onChanger: (changement: Partial<FiltresAnomalies>) => void;
}

interface ProprietesChoix {
  readonly libelle: string;
  readonly tous: string;
  readonly valeur: string;
  readonly options: readonly { readonly valeur: string; readonly libelle: string }[];
  readonly onChoisir: (valeur: string) => void;
}

function Choix({ libelle, tous, valeur, options, onChoisir }: ProprietesChoix) {
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <select id={id} value={valeur} onChange={(evenement) => { onChoisir(evenement.currentTarget.value); }}>
        <option value="">{tous}</option>
        {options.map((option) => <option key={option.valeur} value={option.valeur}>{option.libelle}</option>)}
      </select>
    </div>
  );
}

/** Type, site, état et premier jour examiné ; une valeur vide ne filtre pas (l'état vide montre les anomalies ouvertes). */
export function FiltresListeAnomalies({ filtres, sites, formats, onChanger }: Proprietes) {
  const { t } = formats;
  const idDepuis = useId();
  return (
    <div className="filtres">
      <Choix libelle={t("pilotage.anomalies.filtre.type")} tous={t("pilotage.anomalies.filtre.tousLesTypes")} valeur={filtres.type}
        options={TYPES_ANOMALIE.map((type) => ({ valeur: type, libelle: t(`pilotage.anomalies.type.${type}`) }))}
        onChoisir={(type) => { onChanger({ type }); }} />
      <Choix libelle={t("pilotage.anomalies.filtre.site")} tous={t("pilotage.anomalies.filtre.tousLesSites")} valeur={filtres.siteId}
        options={sites.map((site) => ({ valeur: site.id, libelle: site.nom }))} onChoisir={(siteId) => { onChanger({ siteId }); }} />
      <Choix libelle={t("pilotage.anomalies.filtre.etat")} tous={t("pilotage.anomalies.filtre.ouvertes")} valeur={filtres.etat}
        options={ETATS_ANOMALIE.map((etat) => ({ valeur: etat, libelle: t(`pilotage.anomalies.etat.${etat}`) }))}
        onChoisir={(etat) => { onChanger({ etat }); }} />
      <div className="champ">
        <label htmlFor={idDepuis}>{t("pilotage.anomalies.filtre.depuis")}</label>
        <input id={idDepuis} type="date" value={filtres.depuis} onChange={(evenement) => { onChanger({ depuis: evenement.currentTarget.value }); }} />
      </div>
    </div>
  );
}
