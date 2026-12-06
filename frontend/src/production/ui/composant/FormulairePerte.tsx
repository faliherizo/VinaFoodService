import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useEnregistrerPerte, useJournee } from "../../application/cas-utilisation/useProduction";
import type { Denree, Mets, NatureObjetPerte, NouvellePerte, ReferencesProduction } from "../../domaine/modele/Production";
import { enVigueur, libelleReference, NATURES_OBJET, produiteDuMets } from "../../domaine/regle/production";
import { ChampDenree } from "./ChampDenree";
import { ChampMets } from "./ChampMets";
import { ConfirmationDepassement } from "./ConfirmationDepassement";

/** Code rendu par le serveur quand la perte d'un mets dépasse sa production enregistrée (EF-63). */
export const DEPASSEMENT = "production.perte.depasse-production";

interface Proprietes {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly references: ReferencesProduction;
}

/** La perte refusée attend-elle la confirmation du dépassement ? */
export function attendConfirmation(erreur: unknown): boolean {
  return erreur instanceof ErreurApi && erreur.erreurDuChamp("quantite") === DEPASSEMENT;
}

function NatureObjet({ nature, onChanger }: { readonly nature: NatureObjetPerte; readonly onChanger: (nature: NatureObjetPerte) => void }) {
  const { t } = useTranslation();
  return (
    <fieldset className="champ-formulaire">
      <legend>{t("production.perte.nature")}</legend>
      {NATURES_OBJET.map((valeur) => (
        <label key={valeur} className="case">
          <input type="radio" name="nature" value={valeur} checked={nature === valeur} onChange={() => onChanger(valeur)} />
          {t(`production.perte.natures.${valeur}`)}
        </label>
      ))}
    </fieldset>
  );
}

interface ProprietesObjet {
  readonly nature: NatureObjetPerte;
  readonly erreur: unknown;
  readonly mets: Mets | null;
  readonly denree: Denree | null;
  readonly onMets: (mets: Mets | null) => void;
  readonly onDenree: (denree: Denree | null) => void;
}

function ObjetPerdu({ nature, erreur, mets, denree, onMets, onDenree }: ProprietesObjet) {
  const { t } = useTranslation();
  return nature === "METS"
    ? <ChampMets libelle={t("production.perte.mets")} nom="objet.id" erreur={erreur} choisi={mets} onChoisir={onMets} />
    : <ChampDenree nom="objet.id" erreur={erreur} choisie={denree} onChoisir={onDenree} />;
}

function options(references: ReferencesProduction, cle: "typesRepas" | "categoriesPerte" | "causesPerte", langue: string) {
  return enVigueur(references[cle]).map((valeur) => ({ valeur: valeur.id, libelle: libelleReference(references[cle], valeur.id, langue) }));
}

/** Champs de classement : catégorie et cause (référentiels du tenant), repas et lieu facultatifs, commentaire. */
function Classement({ references, typeRepasId, erreur }: { readonly references: ReferencesProduction; readonly typeRepasId: string;
  readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const lieux = references.lieux.map((lieu) => ({ valeur: lieu.id, libelle: `${lieu.code} — ${lieu.nom}` }));
  return (
    <>
      <ChampSelection libelle={t("production.perte.categorie")} nom="categorieId" options={options(references, "categoriesPerte", i18n.language)}
        optionVide={t("production.choix.choisir")} erreur={erreur} />
      <ChampSelection libelle={t("production.perte.cause")} nom="causeId" options={options(references, "causesPerte", i18n.language)}
        optionVide={t("production.choix.choisir")} erreur={erreur} />
      <ChampSelection libelle={t("production.perte.repas")} nom="typeRepasId" options={options(references, "typesRepas", i18n.language)}
        optionVide={t("production.choix.aucun")} valeurInitiale={typeRepasId} erreur={erreur} />
      <ChampSelection libelle={t("production.perte.lieu")} nom="lieuId" options={lieux} optionVide={t("production.choix.aucun")} erreur={erreur} />
      <ChampFormulaire libelle={t("production.perte.commentaire")} nom="commentaire" erreur={erreur} />
    </>
  );
}

/**
 * Saisie d'une perte (EF-46, EF-50) : mets ou denrée, quantité, catégorie, cause ; si la perte d'un mets dépasse sa production
 * enregistrée, l'enregistrement attend une confirmation explicite (EF-63).
 */
export function FormulairePerte({ siteId, jour, typeRepasId, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const enregistrement = useEnregistrerPerte();
  const journee = useJournee(siteId, jour);
  const [nature, setNature] = useState<NatureObjetPerte>("METS");
  const [mets, setMets] = useState<Mets | null>(null);
  const [denree, setDenree] = useState<Denree | null>(null);
  const [soumise, setSoumise] = useState<{ readonly perte: NouvellePerte; readonly formulaire: HTMLFormElement } | null>(null);
  const envoyer = (perte: NouvellePerte, formulaire: HTMLFormElement) => {
    setSoumise({ perte, formulaire });
    enregistrement.mutate(perte, { onSuccess: () => { formulaire.reset(); setMets(null); setDenree(null); setSoumise(null); } });
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    envoyer({ siteId, jour, nature, objetId: (nature === "METS" ? mets?.id : denree?.id) ?? "", quantite: valeurDuChamp(donnees, "quantite"),
      typeRepasId: valeurDuChamp(donnees, "typeRepasId"), categorieId: valeurDuChamp(donnees, "categorieId"),
      causeId: valeurDuChamp(donnees, "causeId"), lieuId: valeurDuChamp(donnees, "lieuId"), commentaire: valeurDuChamp(donnees, "commentaire"),
      confirmerDepassement: false }, evenement.currentTarget);
  };
  const unite = nature === "DENREE" && denree !== null ? libelleReference(references.unites, denree.unitePrincipaleId, i18n.language)
    : t("production.portionsUnite");
  const produite = soumise === null || journee.data === undefined ? null
    : produiteDuMets(journee.data, soumise.perte.objetId, soumise.perte.typeRepasId);
  return (
    <form onSubmit={soumettre} noValidate aria-label={t("production.perte.formulaire")} className="formulaire-registre">
      {enregistrement.isError && !attendConfirmation(enregistrement.error) && <AlerteErreur erreur={enregistrement.error} />}
      <NatureObjet nature={nature} onChanger={setNature} />
      <ObjetPerdu nature={nature} erreur={enregistrement.error} mets={mets} denree={denree} onMets={setMets} onDenree={setDenree} />
      <ChampFormulaire libelle={t("production.perte.quantite", { unite })} nom="quantite" erreur={enregistrement.error} />
      <Classement references={references} typeRepasId={typeRepasId} erreur={enregistrement.error} />
      {soumise !== null && attendConfirmation(enregistrement.error) && (
        <ConfirmationDepassement produite={produite} enCours={enregistrement.isPending} onRevenir={() => enregistrement.reset()}
          onConfirmer={() => envoyer({ ...soumise.perte, confirmerDepassement: true }, soumise.formulaire)} />
      )}
      <button type="submit" className="pleine-largeur" disabled={enregistrement.isPending}>{t("production.perte.enregistrer")}</button>
      <p role="status">{enregistrement.isSuccess ? t("production.perte.enregistree") : ""}</p>
    </form>
  );
}
