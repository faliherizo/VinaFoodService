import { useId } from "react";
import type { FiltresAlertes as Filtres } from "../../domaine/modele/Alerte";
import type { SitePilotage } from "../../domaine/modele/Rapport";
import { ETATS_ALERTE, GRAVITES_ALERTE, TYPES_ALERTE } from "../../domaine/regle/alertes";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface Proprietes {
  readonly filtres: Filtres;
  readonly sites: readonly SitePilotage[];
  readonly formats: FormatsAlertes;
  readonly onChanger: (filtres: Filtres) => void;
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

/** Site, genre, gravité et état ; une valeur vide ne filtre pas (l'état vide montre les alertes nouvelles et vues). */
export function FiltresAlertes({ filtres, sites, formats, onChanger }: Proprietes) {
  const { t } = formats;
  return (
    <div className="filtres">
      <Choix libelle={t("pilotage.alertes.filtre.site")} tous={t("pilotage.alertes.filtre.tousLesSites")} valeur={filtres.siteId}
        options={sites.map((site) => ({ valeur: site.id, libelle: site.nom }))} onChoisir={(siteId) => { onChanger({ ...filtres, siteId }); }} />
      <Choix libelle={t("pilotage.alertes.filtre.type")} tous={t("pilotage.alertes.filtre.tousLesTypes")} valeur={filtres.type}
        options={TYPES_ALERTE.map((type) => ({ valeur: type, libelle: t(`pilotage.alertes.type.${type}`) }))}
        onChoisir={(type) => { onChanger({ ...filtres, type }); }} />
      <Choix libelle={t("pilotage.alertes.filtre.gravite")} tous={t("pilotage.alertes.filtre.toutesLesGravites")} valeur={filtres.gravite}
        options={GRAVITES_ALERTE.map((gravite) => ({ valeur: gravite, libelle: t(`pilotage.alertes.gravite.${gravite}`) }))}
        onChoisir={(gravite) => { onChanger({ ...filtres, gravite }); }} />
      <Choix libelle={t("pilotage.alertes.filtre.etat")} tous={t("pilotage.alertes.filtre.actives")} valeur={filtres.etat}
        options={ETATS_ALERTE.map((etat) => ({ valeur: etat, libelle: t(`pilotage.alertes.etat.${etat}`) }))}
        onChoisir={(etat) => { onChanger({ ...filtres, etat }); }} />
    </div>
  );
}
