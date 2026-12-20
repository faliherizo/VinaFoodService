import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useCongeler } from "../../application/cas-utilisation/useEcrituresInventaire";
import { useLots, usePositions, useReferencesInventaire } from "../../application/cas-utilisation/useInventaire";
import { PRODUITS_CONGELABLES, type ProduitCongelable, type ReferencesCongelation, type SaisieCongelation } from "../../domaine/modele/Inventaire";
import { dateLimite, estDureeLisible, jourLocal } from "../../domaine/regle/congelation";
import { formaterQuantite } from "../../domaine/regle/quantites";
import { enVigueur, libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly siteId: string;
  readonly references: ReferencesCongelation;
}

/** Ce qui pilote l'affichage pendant la saisie : nature du produit, denrée choisie, jour et durée (aperçu de la date limite). */
interface Choix {
  readonly produit: ProduitCongelable;
  readonly denreeId: string;
  readonly congeleLe: string;
  readonly dureeId: string;
}

function lireSaisie(formulaire: HTMLFormElement): SaisieCongelation {
  const donnees = new FormData(formulaire);
  const champ = (nom: string) => valeurDuChamp(donnees, nom);
  return { produit: champ("produit") === "denree" ? "denree" : "surplus", surplusId: champ("surplusId"), denreeId: champ("denreeId"),
    lotId: champ("lotId"), quantite: champ("quantite"), uniteId: champ("uniteId"), congeleLe: champ("congeleLe"), dureeId: champ("dureeId"),
    lieuId: champ("lieuId"), precision: champ("precision") };
}

/** Surplus (en portions) ou denrée : un choix exclusif, en boutons radio de 56 px. */
function ChoixProduit({ produit, erreur }: { readonly produit: Choix["produit"]; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("produit") : undefined;
  return (
    <fieldset aria-invalid={code !== undefined}>
      <legend>{t("inventaire.congelation.produit")}</legend>
      {PRODUITS_CONGELABLES.map((nature) => (
        <div className="case" key={nature}>
          <input id={`${id}-${nature}`} type="radio" name="produit" value={nature} defaultChecked={produit === nature} />
          <label htmlFor={`${id}-${nature}`}>{t(`inventaire.congelation.nature.${nature}`)}</label>
        </div>
      ))}
      {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </fieldset>
  );
}

function ChampsSurplus({ references, erreur }: { readonly references: ReferencesCongelation; readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const options = references.surplus.map((surplus) => ({ valeur: surplus.id, libelle: t("inventaire.congelation.surplusPropose", {
    nom: surplus.nomMets, portions: formaterQuantite(surplus.portionsCongelables, i18n.language),
    limite: formaterDateCivile(surplus.utiliserAuPlusTard, i18n.language) }) }));
  return (
    <>
      <ChampSelection libelle={t("inventaire.congelation.surplus")} nom="surplusId" options={options} erreur={erreur}
        optionVide={t(options.length === 0 ? "inventaire.congelation.aucunSurplus" : "inventaire.congelation.choisir")} />
      <ChampFormulaire libelle={t("inventaire.congelation.portions")} nom="quantite" erreur={erreur} />
    </>
  );
}

/** Denrée (parmi les premières du site), lot du site non congelé ou stock hors lot, quantité dans une unité de la denrée. */
function ChampsDenree({ siteId, denreeId, erreur }: { readonly siteId: string; readonly denreeId: string; readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const positions = usePositions(siteId, 1).data?.elements ?? [];
  const lots = (useLots(siteId, { aEcheance: false, numero: "" }, 1).data?.elements ?? []).filter((lot) => lot.denreeId === denreeId && lot.congeleLe === null);
  const unites = useReferencesInventaire().data?.unites ?? [];
  const principale = positions.find((position) => position.denreeId === denreeId)?.unitePrincipaleId ?? "";
  return (
    <>
      <ChampSelection libelle={t("inventaire.congelation.denree")} nom="denreeId" erreur={erreur} optionVide={t("inventaire.congelation.choisir")}
        options={positions.map((position) => ({ valeur: position.denreeId, libelle: position.nom }))} />
      <ChampSelection key={`lot-${denreeId}`} libelle={t("inventaire.congelation.lot")} nom="lotId" erreur={erreur}
        optionVide={t("inventaire.congelation.horsLot")} options={lots.map((lot) => ({ valeur: lot.id, libelle: t("inventaire.congelation.lotPropose",
          { numero: lot.numero ?? "—", peremption: lot.peremption === null ? "—" : formaterDateCivile(lot.peremption, i18n.language) }) }))} />
      <ChampFormulaire libelle={t("inventaire.congelation.quantite")} nom="quantite" erreur={erreur} />
      <ChampSelection key={`unite-${denreeId}`} libelle={t("inventaire.congelation.unite")} nom="uniteId" erreur={erreur} valeurInitiale={principale}
        options={unites.map((unite) => ({ valeur: unite.id, libelle: libelleReference(unites, unite.id, i18n.language) }))} />
    </>
  );
}

/** Date limite d'utilisation : calculée, jamais saisie (`output`, pas un champ désactivé). */
function DateLimite({ choix, references }: { readonly choix: Choix; readonly references: ReferencesCongelation }) {
  const { t, i18n } = useTranslation();
  const code = references.durees.find((duree) => duree.id === choix.dureeId)?.code ?? "";
  const limite = dateLimite(choix.congeleLe, code);
  return (
    <p className="pleine-largeur">
      {t("inventaire.congelation.limite")} <output>
        {limite === null ? t("inventaire.congelation.limiteInconnue") : formaterDateCivile(limite, i18n.language)}</output>
    </p>
  );
}

function ChampsRangement({ references, erreur }: { readonly references: ReferencesCongelation; readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const durees = enVigueur(references.durees).filter((duree) => estDureeLisible(duree.code));
  return (
    <>
      <ChampFormulaire libelle={t("inventaire.congelation.congeleLe")} nom="congeleLe" type="date" erreur={erreur} valeurInitiale={jourLocal(new Date())} />
      <ChampSelection libelle={t("inventaire.congelation.duree")} nom="dureeId" erreur={erreur} optionVide={t("inventaire.congelation.choisir")}
        options={durees.map((duree) => ({ valeur: duree.id, libelle: libelleReference(references.durees, duree.id, i18n.language) }))} />
      <ChampSelection libelle={t("inventaire.congelation.lieu")} nom="lieuId" erreur={erreur} optionVide={t("inventaire.congelation.choisir")}
        options={references.lieux.map((lieu) => ({ valeur: lieu.id, libelle: `${lieu.code} — ${lieu.nom}` }))} />
      <ChampFormulaire libelle={t("inventaire.congelation.precision")} nom="precision" aide={t("inventaire.congelation.aidePrecision")} erreur={erreur} />
    </>
  );
}

/** Saisie d'une congélation (EF-44) : produit, quantité, jour, durée du référentiel, emplacement ; la date limite est calculée. */
export function FormulaireCongelation({ siteId, references }: Proprietes) {
  const { t } = useTranslation();
  const congelation = useCongeler();
  const initial: Choix = { produit: references.surplus.length > 0 ? "surplus" : "denree", denreeId: "", congeleLe: jourLocal(new Date()), dureeId: "" };
  const [choix, setChoix] = useState<Choix>(initial);
  const suivre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    const saisie = lireSaisie(evenement.currentTarget);
    setChoix({ produit: saisie.produit, denreeId: saisie.denreeId, congeleLe: saisie.congeleLe, dureeId: saisie.dureeId });
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    congelation.mutate({ siteId, saisie: lireSaisie(formulaire) }, { onSuccess: () => { formulaire.reset(); setChoix(initial); } });
  };
  return (
    <form onSubmit={soumettre} onChange={suivre} noValidate aria-label={t("inventaire.congelation.formulaire")} className="formulaire-registre">
      {congelation.isError && <AlerteErreur erreur={congelation.error} />}
      <ChoixProduit produit={choix.produit} erreur={congelation.error} />
      {choix.produit === "surplus" ? <ChampsSurplus references={references} erreur={congelation.error} />
        : <ChampsDenree siteId={siteId} denreeId={choix.denreeId} erreur={congelation.error} />}
      <ChampsRangement references={references} erreur={congelation.error} />
      <DateLimite choix={choix} references={references} />
      <button type="submit" className="pleine-largeur" disabled={congelation.isPending}>{t("inventaire.congelation.enregistrer")}</button>
      <p role="status" aria-live="polite">{congelation.isSuccess ? t("inventaire.congelation.enregistree") : ""}</p>
    </form>
  );
}
