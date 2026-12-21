import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEnvoyerTransfert } from "../../application/cas-utilisation/useFinance";
import { NATURES, type NatureTransfert, type ObjetTransferable, type ReferencesFinance, type TransfertCree } from "../../domaine/modele/Finance";
import { libelleReference } from "../../domaine/regle/transferts";
import { ChoixObjet } from "../composant/ChoixObjet";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { lotsDesignes, LotsDeLaLigne, type SaisieLots } from "../composant/LotsDeLaLigne";

interface Proprietes {
  readonly siteId: string;
  readonly references: ReferencesFinance;
  readonly onEnvoye: (cree: TransfertCree) => void;
  readonly onFermer: () => void;
}

interface Ligne {
  readonly objet: ObjetTransferable;
  readonly quantite: string;
  readonly lots: SaisieLots;
}

/** Site émetteur et nature : seules les denrées d'un site portent des lots. */
interface Origine {
  readonly siteId: string;
  readonly nature: NatureTransfert;
}

const CHAMPS_ENTETE = ["nature", "siteBeneficiaireId", "typeChargeId"];

/** Une ligne du transfert : quantité saisie, lots d'une denrée, erreurs du serveur reliées, retrait. */
function LigneSaisie({ ligne, rang, unite, origine, erreur, onChanger, onRetirer }: { readonly ligne: Ligne; readonly rang: number;
  readonly unite: string; readonly origine: Origine; readonly erreur: unknown; readonly onChanger: (ligne: Ligne) => void;
  readonly onRetirer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const codes = [codeDuChamp(erreur, `lignes[${String(rang)}].objetId`), codeDuChamp(erreur, `lignes[${String(rang)}].quantite`)];
  const enErreur = codes.some((code) => code !== undefined);
  return (
    <li className="ligne-transfert">
      <div className="champ">
        <label htmlFor={id}>{t("finance.nouveau.quantiteDe", { nom: ligne.objet.nom })}</label>
        <input id={id} inputMode="decimal" value={ligne.quantite} onChange={(evenement) => onChanger({ ...ligne, quantite: evenement.currentTarget.value })}
          aria-invalid={enErreur} aria-describedby={enErreur ? `${id}-erreur` : `${id}-unite`} />
        <p id={`${id}-unite`} className="aide">{t("finance.nouveau.unite", { unite })}</p>
        <div id={`${id}-erreur`}>
          {codes.map((code, position) => <ErreurDeChamp key={position} id={`${id}-erreur-${String(position)}`} code={code} />)}
        </div>
      </div>
      <button type="button" onClick={onRetirer}>{t("finance.nouveau.retirer", { nom: ligne.objet.nom })}</button>
      {origine.nature === "DENREES" && <LotsDeLaLigne siteId={origine.siteId} denreeId={ligne.objet.id} nom={ligne.objet.nom} rang={rang}
        saisie={ligne.lots} erreur={erreur} onChanger={(lots) => onChanger({ ...ligne, lots })} />}
    </li>
  );
}

/** Nature choisie : en changer vide les lignes (une denrée n'est pas un mets). */
function ChoixNature({ nature, onChoisir }: { readonly nature: NatureTransfert; readonly onChoisir: (nature: NatureTransfert) => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("finance.nouveau.nature")}</label>
      <select id={id} value={nature} onChange={(evenement) => onChoisir(evenement.currentTarget.value as NatureTransfert)}>
        {NATURES.map((choix) => <option key={choix} value={choix}>{t(`finance.nature.${choix}`)}</option>)}
      </select>
    </div>
  );
}

/** Lignes du transfert, ou l'invitation à en ajouter ; l'unité d'un mets est la portion. */
function LignesSaisies({ lignes, unites, origine, erreur, onChanger }: { readonly lignes: readonly Ligne[];
  readonly unites: ReferencesFinance["unites"]; readonly origine: Origine; readonly erreur: unknown;
  readonly onChanger: (lignes: readonly Ligne[]) => void }) {
  const { t, i18n } = useTranslation();
  if (lignes.length === 0) return <p>{t("finance.nouveau.aucuneLigne")}</p>;
  return (
    <ol className="lignes-transfert">
      {lignes.map((ligne, rang) => (
        <LigneSaisie key={ligne.objet.id} ligne={ligne} rang={rang} erreur={erreur} origine={origine}
          unite={ligne.objet.uniteId === null ? t("finance.portions") : libelleReference(unites, ligne.objet.uniteId, i18n.language)}
          onChanger={(modifiee) => onChanger(lignes.map((autre, position) => (position === rang ? modifiee : autre)))}
          onRetirer={() => onChanger(lignes.filter((_, position) => position !== rang))} />
      ))}
    </ol>
  );
}

/** « Nouveau transfert » : nature, site destinataire, type de charge interne et lignes ; la valeur est calculée à l'envoi. */
export function ModaleNouveauTransfert({ siteId, references, onEnvoye, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const envoi = useEnvoyerTransfert();
  const [nature, setNature] = useState<NatureTransfert>("DENREES");
  const [lignes, setLignes] = useState<readonly Ligne[]>([]);
  const erreur = envoi.error;
  const destinataires = references.sites.filter((site) => site.actif && site.id !== siteId);
  const choisirNature = (choisie: NatureTransfert) => { setNature(choisie); setLignes([]); };
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    envoi.mutate({ nature, siteEmetteurId: siteId, siteBeneficiaireId: valeurDuChamp(formulaire, "siteBeneficiaireId"),
      typeChargeId: valeurDuChamp(formulaire, "typeChargeId"),
      lignes: lignes.map((ligne) => ({ objetId: ligne.objet.id, quantite: ligne.quantite, lots: lotsDesignes(ligne.lots) })) }, { onSuccess: onEnvoye });
  };
  const champVisible = (champ: string) => CHAMPS_ENTETE.includes(champ) || /^lignes\[\d+]\./.test(champ);
  return (
    <ModaleDialogue titre={t("finance.nouveau.titre")} onFermer={onFermer}>
      <p>{t("finance.nouveau.explication")}</p>
      <form onSubmit={enregistrer} noValidate>
        <ChoixNature nature={nature} onChoisir={choisirNature} />
        <ChampSelection libelle={t("finance.nouveau.destinataire")} nom="siteBeneficiaireId" erreur={erreur}
          optionVide={t("finance.nouveau.choisirDestinataire")}
          options={destinataires.map((site) => ({ valeur: site.id, libelle: `${site.code} — ${site.nom}` }))} />
        <ChampSelection libelle={t("finance.nouveau.typeCharge")} nom="typeChargeId" erreur={erreur} optionVide={t("finance.nouveau.choisirType")}
          options={references.typesCharge.filter((type) => type.enVigueur)
            .map((type) => ({ valeur: type.id, libelle: libelleReference(references.typesCharge, type.id, i18n.language) }))} />
        <ChoixObjet nature={nature} dejaChoisis={lignes.map((ligne) => ligne.objet.id)}
          onAjouter={(objet) => setLignes([...lignes, { objet, quantite: "", lots: {} }])} />
        <LignesSaisies lignes={lignes} unites={references.unites} origine={{ siteId, nature }} erreur={erreur} onChanger={setLignes} />
        <ErreursRestantes erreur={erreur} champs={champVisible} />
        <div className="actions">
          <button type="submit" disabled={envoi.isPending || lignes.length === 0}>{t("finance.nouveau.envoyer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
