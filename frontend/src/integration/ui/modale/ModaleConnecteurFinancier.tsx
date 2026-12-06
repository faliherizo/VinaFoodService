import { useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useProtocolesComptables, useReglerConnecteurFinancier } from "../../application/cas-utilisation/useConnecteurFinancier";
import { CAPACITES_COMPTABLES, type ConnecteurFinancier, type ReglageFinancier } from "../../domaine/modele/ConnecteurFinancier";
import { basculerCapaciteComptable, REGLAGE_INITIAL, texteOuNul } from "../../domaine/regle/connecteurFinancier";
import { Champ } from "./ModaleConnecteur";

interface Proprietes {
  /** `null` : premier réglage. */
  readonly connecteur: ConnecteurFinancier | null;
  readonly onFermer: () => void;
}

interface ProprietesReglage {
  readonly reglage: ReglageFinancier;
  readonly onChanger: (modification: Partial<ReglageFinancier>) => void;
  readonly erreur: unknown;
}

type ChampTexte = "adresse" | "jeton" | "secret";

function ChampsAcces({ reglage, onChanger, erreur }: ProprietesReglage) {
  const { t } = useTranslation();
  const protocoles = useProtocolesComptables();
  const texte = (champ: ChampTexte, type: "url" | "text") => (
    <Champ libelle={t(`integration.financier.reglage.${champ}`)} champ={champ} erreur={erreur}
      aide={t(`integration.financier.reglage.aide.${champ}`)}>
      {(id, decrit, invalide) => <input id={id} type={type} autoComplete="off" value={reglage[champ] ?? ""} aria-describedby={decrit}
        aria-invalid={invalide} onChange={(evenement) => onChanger({ [champ]: texteOuNul(evenement.target.value) })} />}
    </Champ>
  );
  return (
    <>
      <Champ libelle={t("integration.financier.reglage.protocole")} champ="protocole" erreur={erreur}>
        {(id, decrit, invalide) => (
          <select id={id} value={reglage.protocole} aria-describedby={decrit} aria-invalid={invalide}
            onChange={(evenement) => onChanger({ protocole: evenement.target.value })}>
            {(protocoles.data ?? [reglage.protocole]).map((code) => (
              <option key={code} value={code}>{t(`integration.financier.protocoles.${code}`, { defaultValue: code })}</option>
            ))}
          </select>
        )}
      </Champ>
      {texte("adresse", "url")}
      {texte("jeton", "url")}
      {texte("secret", "text")}
    </>
  );
}

type ChampFrequence = "frequenceBudgetsHeures" | "frequenceFacturesHeures";

function ChampsEchanges({ reglage, onChanger, erreur }: ProprietesReglage) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("capacites") : undefined;
  const frequence = (champ: ChampFrequence) => (
    <Champ libelle={t(`integration.financier.reglage.${champ}`)} champ={champ} erreur={erreur} aide={t("integration.financier.reglage.aide.frequence")}>
      {(id, decrit, invalide) => <input id={id} type="number" min={0} max={168} value={reglage[champ]} aria-describedby={decrit}
        aria-invalid={invalide} onChange={(evenement) => onChanger({ [champ]: Number(evenement.target.value) })} />}
    </Champ>
  );
  return (
    <>
      <fieldset>
        <legend>{t("integration.financier.reglage.capacites")}</legend>
        {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        {CAPACITES_COMPTABLES.map((capacite) => (
          <label key={capacite} className="case">
            <input type="checkbox" checked={reglage.capacites.includes(capacite)}
              onChange={() => onChanger({ capacites: basculerCapaciteComptable(reglage.capacites, capacite) })} />
            {t(`integration.financier.capacite.${capacite}`)}
          </label>
        ))}
      </fieldset>
      {frequence("frequenceBudgetsHeures")}
      {frequence("frequenceFacturesHeures")}
      <label className="case">
        <input type="checkbox" checked={reglage.actif} onChange={(evenement) => onChanger({ actif: evenement.target.checked })} />
        {t("integration.financier.reglage.actif")}
      </label>
    </>
  );
}

/** Réglage du connecteur financier sur la version lue : stratégie, adresses OData et OAuth, nom du secret, échanges, fréquences. */
export function ModaleConnecteurFinancier({ connecteur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [reglage, setReglage] = useState<ReglageFinancier>(connecteur?.reglage ?? REGLAGE_INITIAL);
  const regler = useReglerConnecteurFinancier();
  const changer = (modification: Partial<ReglageFinancier>) => setReglage((courant) => ({ ...courant, ...modification }));
  const enregistrer = () => regler.mutate({ reglage, version: connecteur?.version ?? 0 }, { onSuccess: onFermer });
  return (
    <ModaleDialogue titre={t("integration.financier.reglage.titre")} onFermer={onFermer}>
      {regler.isError && <AlerteErreur erreur={regler.error} />}
      <ChampsAcces reglage={reglage} onChanger={changer} erreur={regler.error} />
      <ChampsEchanges reglage={reglage} onChanger={changer} erreur={regler.error} />
      <div className="actions">
        <button type="button" disabled={regler.isPending} onClick={enregistrer}>{t("integration.financier.reglage.enregistrer")}</button>
      </div>
    </ModaleDialogue>
  );
}
