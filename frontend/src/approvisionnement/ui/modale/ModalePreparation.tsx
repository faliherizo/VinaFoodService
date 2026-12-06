import { useId, useState, type ReactNode, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useFournisseursDuSite, usePreparerCommande } from "../../application/cas-utilisation/useCommandes";
import type { Preparation, Site } from "../../domaine/modele/Commande";

const VIDE: Preparation = { siteId: "", fournisseurId: "", du: "", au: "", livraisonLe: "" };
const CHAMPS = ["siteId", "fournisseurId", "du", "au", "livraisonLe"] as const;

interface ProprietesChamp {
  readonly nom: (typeof CHAMPS)[number];
  readonly erreur: Error | null;
  readonly children: (id: string, description: string | undefined, invalide: boolean) => ReactNode;
}

/** Champ libellé dont l'erreur renvoyée par l'API est reliée par `aria-describedby` (3.3.1). */
function Champ({ nom, erreur, children }: ProprietesChamp) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t(`approvisionnement.preparation.${nom}`)}</label>
      {children(id, code === undefined ? undefined : `${id}-erreur`, code !== undefined)}
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

function estErreurDeChamp(erreur: Error | null): boolean {
  return erreur instanceof ErreurApi && CHAMPS.some((champ) => erreur.erreurDuChamp(champ) !== undefined);
}

/** Dates de la préparation : jours de menus couverts et livraison. */
const DATES = ["du", "au", "livraisonLe"] as const;

interface ProprietesDates {
  readonly saisie: Preparation;
  readonly erreur: Error | null;
  readonly onChanger: (champ: keyof Preparation, valeur: string) => void;
}

function ChampsDates({ saisie, erreur, onChanger }: ProprietesDates) {
  return DATES.map((champ) => (
    <Champ key={champ} nom={champ} erreur={erreur}>{(id, description, invalide) => (
      <input id={id} type="date" value={saisie[champ]} aria-invalid={invalide} aria-describedby={description}
        onChange={(evenement) => onChanger(champ, evenement.currentTarget.value)} />)}
    </Champ>
  ));
}

/** Préparation (EF-36) : site, jours de menus couverts, livraison, puis un fournisseur sous contrat ce jour-là. */
export function ModalePreparation({ sites, onFermer }: { readonly sites: readonly Site[]; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [saisie, setSaisie] = useState<Preparation>(VIDE);
  const fournisseurs = useFournisseursDuSite(saisie.livraisonLe === "" ? "" : saisie.siteId, saisie.livraisonLe);
  const preparer = usePreparerCommande();
  const changer = (champ: keyof Preparation, valeur: string) => setSaisie((courante) => ({ ...courante, [champ]: valeur,
    ...(champ === "siteId" || champ === "livraisonLe" ? { fournisseurId: "" } : {}) }));
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    preparer.mutate(saisie, { onSuccess: (id) => { void navigate(`/approvisionnement/commandes/${encodeURIComponent(id)}`); } });
  };
  const erreur = preparer.error;
  return (
    <ModaleDialogue titre={t("approvisionnement.preparation.titre")} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate>
        <p>{t("approvisionnement.preparation.explication")}</p>
        <Champ nom="siteId" erreur={erreur}>{(id, description, invalide) => (
          <select id={id} value={saisie.siteId} aria-invalid={invalide} aria-describedby={description}
            onChange={(evenement) => changer("siteId", evenement.currentTarget.value)}>
            <option value="">{t("approvisionnement.preparation.choisirSite")}</option>
            {sites.map((site) => <option key={site.id} value={site.id}>{`${site.code} — ${site.nom}`}</option>)}
          </select>)}
        </Champ>
        <ChampsDates saisie={saisie} erreur={erreur} onChanger={changer} />
        <ChoixFournisseur saisie={saisie} erreur={erreur} fournisseurs={fournisseurs.data ?? []}
          onChanger={(valeur) => changer("fournisseurId", valeur)} />
        {fournisseurs.isError && <AlerteErreur erreur={fournisseurs.error} />}
        {erreur !== null && !estErreurDeChamp(erreur) && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={preparer.isPending}>{t("approvisionnement.preparation.preparer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}

interface ProprietesChoix {
  readonly saisie: Preparation;
  readonly erreur: Error | null;
  readonly fournisseurs: readonly { readonly id: string; readonly nom: string }[];
  readonly onChanger: (valeur: string) => void;
}

/** Fournisseurs sous contrat au site le jour de livraison ; sans site ni jour, le choix attend (aide écrite). */
function ChoixFournisseur({ saisie, erreur, fournisseurs, onChanger }: ProprietesChoix) {
  const { t } = useTranslation();
  const estPret = saisie.siteId !== "" && saisie.livraisonLe !== "";
  const aide = estPret && fournisseurs.length === 0 ? "aucunFournisseur" : "aideFournisseur";
  return (
    <Champ nom="fournisseurId" erreur={erreur}>{(id, description, invalide) => (
      <>
        <select id={id} value={saisie.fournisseurId} disabled={!estPret} aria-invalid={invalide}
          aria-describedby={[`${id}-aide`, description].filter(Boolean).join(" ")}
          onChange={(evenement) => onChanger(evenement.currentTarget.value)}>
          <option value="">{t("approvisionnement.preparation.choisirFournisseur")}</option>
          {fournisseurs.map((fournisseur) => <option key={fournisseur.id} value={fournisseur.id}>{fournisseur.nom}</option>)}
        </select>
        <p id={`${id}-aide`}>{t(`approvisionnement.preparation.${aide}`)}</p>
      </>)}
    </Champ>
  );
}
