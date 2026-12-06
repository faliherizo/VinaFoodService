import { useId, useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useFournisseursConnectables, useProtocoles, useReglerConnecteur } from "../../application/cas-utilisation/useEchanges";
import { CAPACITES, type ConnecteurFournisseur, type ReglageConnecteur } from "../../domaine/modele/Echanges";
import { basculerCapacite, REGLAGE_INITIAL } from "../../domaine/regle/echanges";

interface Proprietes {
  /** Absent : premier réglage d'un fournisseur à choisir. */
  readonly connecteur?: ConnecteurFournisseur | undefined;
  readonly onFermer: () => void;
}

type Changer = (modification: Partial<ReglageConnecteur>) => void;

interface ProprietesChamp {
  readonly libelle: string;
  readonly champ: string;
  readonly erreur: unknown;
  readonly aide?: string;
  readonly children: (id: string, decrit: string | undefined, invalide: boolean) => ReactNode;
}

/** Champ libellé ; l'erreur de l'API sur ce champ est affichée dessous et reliée (WCAG 3.3.1). */
export function Champ({ libelle, champ, erreur, aide, children }: ProprietesChamp) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
  const decrit = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      {children(id, decrit === "" ? undefined : decrit, code !== undefined)}
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

interface ProprietesReglage {
  readonly reglage: ReglageConnecteur;
  readonly onChanger: Changer;
  readonly erreur: unknown;
}

function ChampsAdresse({ reglage, onChanger, erreur }: ProprietesReglage) {
  const { t } = useTranslation();
  const protocoles = useProtocoles();
  return (
    <>
      <Champ libelle={t("integration.echanges.reglage.protocole")} champ="protocole" erreur={erreur}>
        {(id, decrit, invalide) => (
          <select id={id} value={reglage.protocole} aria-describedby={decrit} aria-invalid={invalide}
            onChange={(evenement) => onChanger({ protocole: evenement.target.value })}>
            {(protocoles.data ?? [reglage.protocole]).map((code) => (
              <option key={code} value={code}>{t(`integration.echanges.protocoles.${code}`, { defaultValue: code })}</option>
            ))}
          </select>
        )}
      </Champ>
      <Champ libelle={t("integration.echanges.reglage.adresse")} champ="adresse" erreur={erreur} aide={t("integration.echanges.reglage.aideAdresse")}>
        {(id, decrit, invalide) => <input id={id} type="url" value={reglage.adresse ?? ""} aria-describedby={decrit} aria-invalid={invalide}
          onChange={(evenement) => onChanger({ adresse: evenement.target.value === "" ? null : evenement.target.value })} />}
      </Champ>
      <Champ libelle={t("integration.echanges.reglage.secret")} champ="secret" erreur={erreur} aide={t("integration.echanges.reglage.aideSecret")}>
        {(id, decrit, invalide) => <input id={id} type="text" autoComplete="off" value={reglage.secret ?? ""} aria-describedby={decrit}
          aria-invalid={invalide} onChange={(evenement) => onChanger({ secret: evenement.target.value === "" ? null : evenement.target.value })} />}
      </Champ>
    </>
  );
}

function ChampsEchanges({ reglage, onChanger, erreur }: ProprietesReglage) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("capacites") : undefined;
  return (
    <>
      <fieldset>
        <legend>{t("integration.echanges.reglage.capacites")}</legend>
        {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        {CAPACITES.map((capacite) => (
          <label key={capacite} className="case">
            <input type="checkbox" checked={reglage.capacites.includes(capacite)}
              onChange={() => onChanger({ capacites: basculerCapacite(reglage.capacites, capacite) })} />
            {t(`integration.echanges.capacite.${capacite}`)}
          </label>
        ))}
      </fieldset>
      <Champ libelle={t("integration.echanges.reglage.frequence")} champ="frequenceHeures" erreur={erreur} aide={t("integration.echanges.reglage.aideFrequence")}>
        {(id, decrit, invalide) => <input id={id} type="number" min={0} max={168} value={reglage.frequenceHeures} aria-describedby={decrit}
          aria-invalid={invalide} onChange={(evenement) => onChanger({ frequenceHeures: Number(evenement.target.value) })} />}
      </Champ>
      <label className="case">
        <input type="checkbox" checked={reglage.actif} onChange={(evenement) => onChanger({ actif: evenement.target.checked })} />
        {t("integration.echanges.reglage.actif")}
      </label>
    </>
  );
}

interface ProprietesFournisseur {
  readonly valeur: string;
  readonly onChanger: (fournisseur: string) => void;
}

function ChoixFournisseur({ valeur, onChanger }: ProprietesFournisseur) {
  const { t } = useTranslation();
  const fournisseurs = useFournisseursConnectables();
  return (
    <Champ libelle={t("integration.echanges.reglage.fournisseur")} champ="fournisseur" erreur={undefined}>
      {(id) => (
        <select id={id} value={valeur} onChange={(evenement) => onChanger(evenement.target.value)}>
          <option value="">{t("integration.echanges.reglage.choisirFournisseur")}</option>
          {(fournisseurs.data ?? []).map((fournisseur) => <option key={fournisseur.id} value={fournisseur.id}>{fournisseur.nom}</option>)}
        </select>
      )}
    </Champ>
  );
}

/** Réglage d'un connecteur sur la version lue : stratégie, adresse sur un hôte autorisé, nom du secret, échanges, fréquence. */
export function ModaleConnecteur({ connecteur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [fournisseur, setFournisseur] = useState(connecteur?.fournisseur ?? "");
  const [reglage, setReglage] = useState<ReglageConnecteur>(connecteur?.reglage ?? REGLAGE_INITIAL);
  const regler = useReglerConnecteur();
  const changer: Changer = (modification) => setReglage((courant) => ({ ...courant, ...modification }));
  const enregistrer = () => regler.mutate({ fournisseur, reglage, version: connecteur?.version ?? 0 }, { onSuccess: onFermer });
  const titre = connecteur === undefined ? t("integration.echanges.connecteurs.relier")
    : t("integration.echanges.connecteurs.reglerLe", { nom: connecteur.fournisseurNom });
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      {regler.isError && <AlerteErreur erreur={regler.error} />}
      {connecteur === undefined && <ChoixFournisseur valeur={fournisseur} onChanger={setFournisseur} />}
      <ChampsAdresse reglage={reglage} onChanger={changer} erreur={regler.error} />
      <ChampsEchanges reglage={reglage} onChanger={changer} erreur={regler.error} />
      <div className="actions">
        <button type="button" disabled={regler.isPending || fournisseur === ""} onClick={enregistrer}>
          {t("integration.echanges.reglage.enregistrer")}
        </button>
      </div>
    </ModaleDialogue>
  );
}
