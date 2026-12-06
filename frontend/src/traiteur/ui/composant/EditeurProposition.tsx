import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useDenreesTraiteur, useMetsTraiteur } from "../../application/cas-utilisation/useTraiteur";
import type { LignePropositionSaisie, Reference } from "../../domaine/modele/Traiteur";
import { ajouterLigne, changerQuantite, libelleReference, LIGNES_MAXIMALES, retirerLigne } from "../../domaine/regle/traiteur";

interface Proprietes {
  readonly lignes: readonly LignePropositionSaisie[];
  readonly onLignes: (lignes: readonly LignePropositionSaisie[]) => void;
  readonly unites: readonly Reference[];
  /** Portions proposées par défaut pour un mets : le nombre de personnes. */
  readonly personnes: number;
  readonly erreur: unknown;
}

function LigneProposition({ ligne, rang, unites, erreur, onQuantite, onRetirer }: {
  readonly ligne: LignePropositionSaisie; readonly rang: number; readonly unites: readonly Reference[]; readonly erreur: unknown;
  readonly onQuantite: (quantite: string) => void; readonly onRetirer: () => void;
}) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const unite = ligne.uniteId === null ? t("traiteur.proposition.portions")
    : libelleReference(unites, ligne.uniteId, i18n.language);
  const codes = erreur instanceof ErreurApi ? [erreur.erreurDuChamp(`proposition[${String(rang)}].objetId`),
    erreur.erreurDuChamp(`proposition[${String(rang)}].quantite`)].filter((code) => code !== undefined) : [];
  return (
    <li className="ligne-proposition">
      <label htmlFor={id}>{t("traiteur.proposition.quantite", { nom: ligne.nom, unite })}</label>
      <input id={id} type="number" value={ligne.quantite} aria-invalid={codes.length > 0}
        aria-describedby={codes.length > 0 ? `${id}-erreur` : undefined} onChange={(evenement) => { onQuantite(evenement.target.value); }} />
      {codes.length > 0 && (
        <p id={`${id}-erreur`} className="erreur-champ">{codes.map((code) => t(`commun.erreur.${code}`)).join(" ")}</p>
      )}
      <button type="button" className="destructeur" onClick={onRetirer}>{t("traiteur.proposition.retirer", { nom: ligne.nom })}</button>
    </li>
  );
}

function AjoutMets({ onAjouter }: { readonly onAjouter: (id: string, nom: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  const [page, setPage] = useState(1);
  const [choix, setChoix] = useState("");
  const mets = useMetsTraiteur(page);
  const elements = mets.data?.elements ?? [];
  const totalPages = mets.data?.totalPages ?? 1;
  const ajouter = () => {
    elements.filter((element) => element.id === choix).forEach((element) => { onAjouter(element.id, element.nom); });
  };
  return (
    <fieldset className="ajout-article">
      <legend>{t("traiteur.proposition.ajouterMets")}</legend>
      <label htmlFor={id}>{t("traiteur.proposition.mets")}</label>
      <select id={id} value={choix} onChange={(evenement) => { setChoix(evenement.target.value); }}>
        <option value="">{t("traiteur.choisir")}</option>
        {elements.map((element) => <option key={element.id} value={element.id}>{element.nom}</option>)}
      </select>
      <div className="actions">
        <button type="button" disabled={page <= 1} onClick={() => { setPage(page - 1); }}>{t("traiteur.proposition.metsPrecedents")}</button>
        <button type="button" disabled={page >= totalPages} onClick={() => { setPage(page + 1); }}>
          {t("traiteur.proposition.metsSuivants")}
        </button>
        <button type="button" disabled={choix === ""} onClick={ajouter}>{t("traiteur.proposition.ajouterLeMets")}</button>
      </div>
    </fieldset>
  );
}

function AjoutDenree({ onAjouter }: { readonly onAjouter: (id: string, nom: string, uniteId: string) => void }) {
  const { t } = useTranslation();
  const idRecherche = useId();
  const idChoix = useId();
  const [texte, setTexte] = useState("");
  const [choix, setChoix] = useState("");
  const denrees = useDenreesTraiteur(texte).data ?? [];
  const ajouter = () => {
    denrees.filter((denree) => denree.id === choix).forEach((denree) => { onAjouter(denree.id, denree.nom, denree.unitePrincipaleId); });
  };
  return (
    <fieldset className="ajout-article">
      <legend>{t("traiteur.proposition.ajouterDenree")}</legend>
      <label htmlFor={idRecherche}>{t("traiteur.proposition.rechercherDenree")}</label>
      <p id={`${idRecherche}-aide`}>{t("traiteur.proposition.aideDenree")}</p>
      <input id={idRecherche} type="search" value={texte} aria-describedby={`${idRecherche}-aide`}
        onChange={(evenement) => { setTexte(evenement.target.value); setChoix(""); }} />
      <label htmlFor={idChoix}>{t("traiteur.proposition.denree")}</label>
      <select id={idChoix} value={choix} onChange={(evenement) => { setChoix(evenement.target.value); }}>
        <option value="">{t("traiteur.proposition.denreesTrouvees", { nombre: denrees.length })}</option>
        {denrees.map((denree) => <option key={denree.id} value={denree.id}>{denree.nom}</option>)}
      </select>
      <div className="actions">
        <button type="button" disabled={choix === ""} onClick={ajouter}>{t("traiteur.proposition.ajouterLaDenree")}</button>
      </div>
    </fieldset>
  );
}

/** Proposition du chef : mets du bottin en portions, denrées dans leur unité principale ; au plus trente lignes. */
export function EditeurProposition({ lignes, onLignes, unites, personnes, erreur }: Proprietes) {
  const { t } = useTranslation();
  const codeListe = erreur instanceof ErreurApi ? erreur.erreurDuChamp("proposition") : undefined;
  return (
    <section aria-labelledby="titre-proposition" className="proposition">
      <h3 id="titre-proposition">{t("traiteur.proposition.titre")}</h3>
      {codeListe !== undefined && <p className="erreur-champ">{t(`commun.erreur.${codeListe}`)}</p>}
      {lignes.length === 0 ? <p>{t("traiteur.proposition.aucune")}</p> : (
        <ul className="lignes-proposition">
          {lignes.map((ligne, rang) => (
            <LigneProposition key={`${ligne.nature}-${ligne.objetId}`} ligne={ligne} rang={rang} unites={unites} erreur={erreur}
              onQuantite={(quantite) => { onLignes(changerQuantite(lignes, rang, quantite)); }}
              onRetirer={() => { onLignes(retirerLigne(lignes, rang)); }} />
          ))}
        </ul>
      )}
      {lignes.length >= LIGNES_MAXIMALES ? <p>{t("traiteur.proposition.pleine", { maximum: LIGNES_MAXIMALES })}</p> : (
        <div className="ajouts-proposition">
          <AjoutMets onAjouter={(id, nom) => {
            onLignes(ajouterLigne(lignes, { nature: "METS", objetId: id, nom, quantite: String(personnes), uniteId: null }));
          }} />
          <AjoutDenree onAjouter={(id, nom, uniteId) => {
            onLignes(ajouterLigne(lignes, { nature: "DENREE", objetId: id, nom, quantite: "1", uniteId }));
          }} />
        </div>
      )}
    </section>
  );
}
