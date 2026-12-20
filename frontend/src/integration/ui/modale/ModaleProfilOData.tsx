import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRemplacerProfilOData } from "../../application/cas-utilisation/useConnecteurFinancier";
import {
  CHAMPS_ODATA, COLLECTIONS_ODATA, ENVOIS_SECRET, type EnvoiSecret, type ProfilOData,
} from "../../domaine/modele/ConnecteurFinancier";
import { Champ } from "./ModaleConnecteur";

interface ProprietesNoms {
  readonly legende: string;
  readonly groupe: "collections" | "champs";
  readonly codes: readonly string[];
  readonly noms: Readonly<Record<string, string>>;
  readonly onChanger: (code: string, nom: string) => void;
  readonly erreur: unknown;
}

/** Un nom distant par code logique ; l'erreur de l'API est rendue sous le champ qu'elle nomme (`collections.BUDGETS`). */
function NomsDistants({ legende, groupe, codes, noms, onChanger, erreur }: ProprietesNoms) {
  const { t } = useTranslation();
  const prefixe = groupe === "collections" ? "collection" : "champ";
  return (
    <fieldset>
      <legend>{legende}</legend>
      {codes.map((code) => (
        <Champ key={code} libelle={t(`integration.financier.profil.${prefixe}.${code}`)} champ={`${groupe}.${code}`} erreur={erreur}>
          {(id, decrit, invalide) => <input id={id} type="text" autoComplete="off" spellCheck={false} maxLength={128}
            value={noms[code] ?? ""} aria-describedby={decrit} aria-invalid={invalide}
            onChange={(evenement) => onChanger(code, evenement.target.value)} />}
        </Champ>
      ))}
    </fieldset>
  );
}

/** Champ du filtre incrémental et envoi du secret au point de jeton. */
function ReglagesEchange({ profil, onChanger, erreur }: { readonly profil: ProfilOData;
  readonly onChanger: (modification: Partial<ProfilOData>) => void; readonly erreur: unknown }) {
  const { t } = useTranslation();
  return (
    <>
      <Champ libelle={t("integration.financier.profil.filtreIncremental")} champ="filtreIncremental" erreur={erreur}
        aide={t("integration.financier.profil.aide.filtreIncremental")}>
        {(id, decrit, invalide) => <input id={id} type="text" autoComplete="off" spellCheck={false} maxLength={128}
          value={profil.filtreIncremental} aria-describedby={decrit} aria-invalid={invalide}
          onChange={(evenement) => onChanger({ filtreIncremental: evenement.target.value })} />}
      </Champ>
      <Champ libelle={t("integration.financier.profil.envoiSecret")} champ="envoiSecret" erreur={erreur}
        aide={t("integration.financier.profil.aide.envoiSecret")}>
        {(id, decrit, invalide) => (
          <select id={id} value={profil.envoiSecret} aria-describedby={decrit} aria-invalid={invalide}
            onChange={(evenement) => onChanger({ envoiSecret: evenement.target.value as EnvoiSecret })}>
            {ENVOIS_SECRET.map((envoi) => <option key={envoi} value={envoi}>{t(`integration.financier.profil.envoi.${envoi}`)}</option>)}
          </select>
        )}
      </Champ>
    </>
  );
}

/** Remplacement du profil OData sur la version lue : chaque nom est un identifiant OData simple, jugé par le serveur. */
export function ModaleProfilOData({ profil, onFermer }: { readonly profil: ProfilOData; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const [saisie, setSaisie] = useState<ProfilOData>(profil);
  const remplacer = useRemplacerProfilOData();
  const changer = (modification: Partial<ProfilOData>) => setSaisie((courant) => ({ ...courant, ...modification }));
  return (
    <ModaleDialogue titre={t("integration.financier.profil.titreModale")} onFermer={onFermer}>
      {remplacer.isError && <AlerteErreur erreur={remplacer.error} />}
      <NomsDistants legende={t("integration.financier.profil.collections")} groupe="collections" codes={COLLECTIONS_ODATA}
        noms={saisie.collections} erreur={remplacer.error}
        onChanger={(code, nom) => changer({ collections: { ...saisie.collections, [code]: nom } })} />
      <NomsDistants legende={t("integration.financier.profil.champs")} groupe="champs" codes={CHAMPS_ODATA} noms={saisie.champs}
        erreur={remplacer.error} onChanger={(code, nom) => changer({ champs: { ...saisie.champs, [code]: nom } })} />
      <ReglagesEchange profil={saisie} onChanger={changer} erreur={remplacer.error} />
      <div className="actions">
        <button type="button" disabled={remplacer.isPending} onClick={() => remplacer.mutate(saisie, { onSuccess: onFermer })}>
          {t("integration.financier.profil.enregistrer")}
        </button>
      </div>
    </ModaleDialogue>
  );
}
