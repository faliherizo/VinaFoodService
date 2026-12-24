import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useActionReception, useLieuxReception } from "../../application/cas-utilisation/useReceptions";
import type {
  ArticleReception, MotifRetour, PropositionAvis, Reception, SaisieConstat, Substitut, Substitution,
} from "../../domaine/modele/Reception";
import { quantiteSaisie } from "../../domaine/regle/commandes";
import { prixSaisi, substitutDuProduit } from "../../domaine/regle/receptions";
import { SelecteurSubstitut } from "../composant/SelecteurSubstitut";

const INVALIDE = "commun.validation.invalide";
const QUANTITE_INVALIDE = "approvisionnement.reception.quantite-invalide";

interface Proprietes {
  readonly reception: Reception;
  readonly article: ArticleReception;
  readonly motifs: readonly MotifRetour[];
  /** Proposition de l'avis du fournisseur pour un article encore à constater (VF-53) ; `null` : aucune. */
  readonly proposition: PropositionAvis | null;
  readonly onEnregistre: () => void;
  readonly onFermer: () => void;
}

/** Choix exclusif à deux options, groupé dans un `fieldset` dont la légende nomme la question (1.3.1). */
function ChoixBinaire({ legende, nom, oui, non, valeur, onChanger, aide }: { readonly legende: string; readonly nom: string;
  readonly oui: string; readonly non: string; readonly valeur: boolean; readonly onChanger: (valeur: boolean) => void;
  readonly aide?: string }) {
  const id = useId();
  return (
    <fieldset className="choix-binaire" aria-describedby={aide === undefined ? undefined : `${id}-aide`}>
      <legend>{legende}</legend>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      <label className="case"><input type="radio" name={nom} checked={valeur} onChange={() => onChanger(true)} />{oui}</label>
      <label className="case"><input type="radio" name={nom} checked={!valeur} onChange={() => onChanger(false)} />{non}</label>
    </fieldset>
  );
}

/** Choix faits par les cases et boutons radio du constat. */
interface Choix {
  readonly estConforme: boolean;
  readonly estSubstitue: boolean;
  readonly estAcceptee: boolean;
  /** Article du fournisseur livré à la place (VF-91) ; `null` : substitution décrite seulement. */
  readonly substitut: Substitut | null;
}

function choixInitial(article: ArticleReception, proposition: PropositionAvis | null): Choix {
  const substitution = article.constat?.substitution ?? null;
  return { estConforme: (article.constat?.quantiteRetournee ?? 0) === 0,
    estSubstitue: substitution !== null || proposition?.codeSubstitut != null, ...choixSubstitution(substitution) };
}

/** Décision et article substitué du dernier constat ; sans substitution, acceptée par défaut et sans article. */
function choixSubstitution(substitution: Substitution | null): Pick<Choix, "estAcceptee" | "substitut"> {
  return substitution === null ? { estAcceptee: true, substitut: null }
    : { estAcceptee: substitution.estAcceptee, substitut: substitutDuProduit(substitution.produit) };
}

/** Valeurs initiales des champs : le dernier constat, sinon la proposition de l'avis, sinon la quantité commandée. */
interface Initiales {
  readonly quantiteLivree: string;
  readonly peremptionLe: string;
  readonly numeroLot: string;
  readonly description: string;
}

function initiales(article: ArticleReception, proposition: PropositionAvis | null, substitut: (code: string) => string): Initiales {
  const constat = article.constat;
  if (constat !== null) {
    return { quantiteLivree: String(constat.quantiteLivree), peremptionLe: constat.peremptionLe ?? "", numeroLot: constat.numeroLot ?? "",
      description: constat.substitution?.description ?? "" };
  }
  return proposition === null ? { quantiteLivree: String(article.commandee), peremptionLe: "", numeroLot: "", description: "" }
    : proposees(proposition, substitut);
}

function proposees(proposition: PropositionAvis, substitut: (code: string) => string): Initiales {
  const code = proposition.codeSubstitut;
  return { quantiteLivree: String(proposition.quantiteLivree), peremptionLe: proposition.peremptionLe ?? "",
    numeroLot: proposition.lot ?? "", description: code === null ? "" : substitut(code) };
}

/** Mention de la proposition : l'avis qui la fonde et le lot annoncé ; la personne vérifie, corrige, puis enregistre. */
function MentionProposition({ proposition }: { readonly proposition: PropositionAvis }) {
  const { t } = useTranslation();
  return (
    <div className="proposition-avis">
      <p>{t("approvisionnement.reception.avis.propose", { numero: proposition.numeroAvis })}</p>
      {proposition.lot !== null && <p>{t("approvisionnement.reception.avis.lot", { lot: proposition.lot })}</p>}
    </div>
  );
}

function refusSi(estRefuse: boolean, champ: string, code: string): readonly { champ: string; code: string }[] {
  return estRefuse ? [{ champ, code }] : [];
}

/** Prix de la substitution : absent (`undefined`) si laissé vide, `null` s'il est hors règles. */
function prixDeSubstitution(texte: string): number | null | undefined {
  return texte.trim() === "" ? undefined : prixSaisi(texte);
}

/** Saisie lue du formulaire ; les quantités et le prix hors règles sont refusés avant l'envoi, par champ. */
function lireSaisie(formulaire: FormData, choix: Choix): SaisieConstat | ErreurApi {
  const texte = (nom: string) => valeurDuChamp(formulaire, nom);
  const livree = quantiteSaisie(texte("quantiteLivree"));
  const retournee = choix.estConforme ? undefined : quantiteSaisie(texte("quantiteRetournee"));
  const prix = choix.estSubstitue ? prixDeSubstitution(texte("substitution.prix")) : undefined;
  const erreurs = [...refusSi(livree === null, "quantiteLivree", QUANTITE_INVALIDE),
    ...refusSi(retournee === null, "quantiteRetournee", QUANTITE_INVALIDE),
    ...refusSi(prix === null, "substitution.prix", "approvisionnement.reception.prix-invalide")];
  if (erreurs.length > 0) return new ErreurApi(400, INVALIDE, erreurs);
  const substitut = choix.substitut;
  return { quantiteLivree: livree, estConforme: choix.estConforme, motifRetourId: choix.estConforme ? "" : texte("motifRetourId"),
    quantiteRetournee: retournee ?? null, peremptionLe: texte("peremptionLe"), numeroLot: texte("numeroLot"),
    lieuStockageId: texte("lieuStockageId"), substitution: choix.estSubstitue
      ? { description: texte("substitution.description"), prix: prix ?? null, estAcceptee: choix.estAcceptee,
        produit: substitut === null ? null : { denreeId: substitut.denreeId, articleId: substitut.articleId } } : null };
}

/** Champs de la non-conformité : motif du référentiel du tenant (en vigueur) et quantité retournée. */
function ChampsRetour({ article, motifs, erreur }: { readonly article: ArticleReception; readonly motifs: readonly MotifRetour[];
  readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const options = motifs.filter((motif) => motif.estEnVigueur || motif.id === article.constat?.motifRetourId)
    .map((motif) => ({ valeur: motif.id, libelle: libelleTraduit(motif.libelles, i18n.language, motif.code) }));
  return (
    <>
      <ChampSelection libelle={t("approvisionnement.reception.constat.motif")} nom="motifRetourId" options={options} erreur={erreur}
        optionVide={t("approvisionnement.reception.constat.choisirMotif")} valeurInitiale={article.constat?.motifRetourId ?? ""} />
      <ChampFormulaire libelle={t("approvisionnement.reception.constat.quantiteRetournee", { format: article.format })}
        nom="quantiteRetournee" erreur={erreur} aide={t("approvisionnement.reception.constat.aideQuantite")}
        valeurInitiale={article.constat === null || article.constat.quantiteRetournee === 0 ? "" : String(article.constat.quantiteRetournee)} />
    </>
  );
}

interface ProprietesSubstitution {
  readonly commandeId: string;
  readonly article: ArticleReception;
  readonly erreur: unknown;
  readonly choix: Choix;
  readonly onChoisir: (choix: Choix) => void;
  readonly description: string;
}

/**
 * Champs de la substitution : article du fournisseur livré à la place (VF-91, facultatif), description (facultative une fois l'article
 * choisi), prix s'il diffère, décision du chef.
 */
function ChampsSubstitution({ commandeId, article, erreur, choix, onChoisir, description }: ProprietesSubstitution) {
  const { t } = useTranslation();
  const substitution = article.constat?.substitution ?? null;
  return (
    <>
      <SelecteurSubstitut commandeId={commandeId} article={article} choisi={choix.substitut} erreur={erreur}
        onChoisir={(substitut) => onChoisir({ ...choix, substitut })} />
      <ChampFormulaire libelle={t("approvisionnement.reception.constat.description")} nom="substitution.description" erreur={erreur}
        {...(choix.substitut === null ? {} : { aide: t("approvisionnement.reception.constat.aideDescription") })}
        valeurInitiale={description} />
      <ChampFormulaire libelle={t("approvisionnement.reception.constat.prix")} nom="substitution.prix" erreur={erreur}
        aide={t("approvisionnement.reception.constat.aidePrix")}
        valeurInitiale={substitution?.prix === null || substitution?.prix === undefined ? "" : String(substitution.prix)} />
      <ChoixBinaire legende={t("approvisionnement.reception.constat.decision")} nom="decision" valeur={choix.estAcceptee}
        onChanger={(estAcceptee) => onChoisir({ ...choix, estAcceptee })}
        oui={t("approvisionnement.reception.constat.accepter")} non={t("approvisionnement.reception.constat.refuser")}
        aide={t("approvisionnement.reception.constat.aideRefus")} />
    </>
  );
}

/**
 * Refus qu'aucun champ affiché ne porte (ex. une substitution refusée sans retour, sur la quantité retournée masquée) : annoncés en
 * alerte, pour que le message dise toujours quoi corriger.
 */
function ErreursNonAffichees({ erreur, visibles }: { readonly erreur: Error; readonly visibles: readonly string[] }) {
  const { t } = useTranslation();
  if (!(erreur instanceof ErreurApi) || erreur.erreurs.length === 0) return <AlerteErreur erreur={erreur} />;
  const masquees = erreur.erreurs.filter((champ) => !visibles.includes(champ.champ));
  if (masquees.length === 0) return null;
  return (
    <div role="alert" className="alerte-erreur">
      {masquees.map((champ) => <p key={`${champ.champ}-${champ.code}`}>{t(`commun.erreur.${champ.code}`)}</p>)}
    </div>
  );
}

/** Lieu de stockage du site où ranger le lot reçu (VF-91) : proposé une fois les lieux lus, pour que le choix enregistré s'affiche. */
function ChampLieu({ commandeId, article, erreur }: { readonly commandeId: string; readonly article: ArticleReception;
  readonly erreur: unknown }) {
  const { t } = useTranslation();
  const lieux = useLieuxReception(commandeId);
  if (lieux.isError) return <AlerteErreur erreur={lieux.error} />;
  if (!lieux.isSuccess) return <p role="status">{t("commun.chargement")}</p>;
  return (
    <ChampSelection libelle={t("approvisionnement.reception.constat.lieu")} nom="lieuStockageId" erreur={erreur}
      aide={t("approvisionnement.reception.constat.aideLieu")} optionVide={t("approvisionnement.reception.constat.aucunLieu")}
      options={lieux.data.map((lieu) => ({ valeur: lieu.id, libelle: lieu.nom === "" ? lieu.code : `${lieu.nom} (${lieu.code})` }))}
      valeurInitiale={article.constat?.lieuStockageId ?? ""} />
  );
}

interface ProprietesChamps {
  readonly commandeId: string;
  readonly article: ArticleReception;
  readonly motifs: readonly MotifRetour[];
  readonly erreur: Error | null;
  readonly choix: Choix;
  readonly initiales: Initiales;
  readonly onChoisir: (choix: Choix) => void;
}

/** Champs du constat : quantité livrée, qualité (et retour), substitution, péremption, lot du fournisseur et lieu de stockage. */
function ChampsConstat({ commandeId, article, motifs, erreur, choix, initiales, onChoisir }: ProprietesChamps) {
  const { t } = useTranslation();
  return (
    <>
      <ChampFormulaire libelle={t("approvisionnement.reception.constat.quantiteLivree", { format: article.format })} nom="quantiteLivree"
        erreur={erreur} aide={t("approvisionnement.reception.constat.aideQuantite")}
        valeurInitiale={initiales.quantiteLivree} />
      <ChoixBinaire legende={t("approvisionnement.reception.constat.qualite", { denree: article.denree })} nom="qualite"
        oui={t("approvisionnement.reception.constat.conforme")} non={t("approvisionnement.reception.constat.nonConforme")}
        valeur={choix.estConforme} onChanger={(estConforme) => onChoisir({ ...choix, estConforme })} />
      {!choix.estConforme && <ChampsRetour article={article} motifs={motifs} erreur={erreur} />}
      <label className="case"><input type="checkbox" checked={choix.estSubstitue}
        onChange={(evenement) => onChoisir({ ...choix, estSubstitue: evenement.currentTarget.checked })} />
        {t("approvisionnement.reception.constat.estSubstitue")}</label>
      {choix.estSubstitue && <ChampsSubstitution commandeId={commandeId} article={article} erreur={erreur} choix={choix}
        description={initiales.description} onChoisir={onChoisir} />}
      <ChampFormulaire libelle={t("approvisionnement.reception.constat.peremption")} nom="peremptionLe" type="date" erreur={erreur}
        valeurInitiale={initiales.peremptionLe} />
      <ChampFormulaire libelle={t("approvisionnement.reception.constat.numeroLot")} nom="numeroLot" erreur={erreur}
        aide={t("approvisionnement.reception.constat.aideNumeroLot")} valeurInitiale={initiales.numeroLot} />
      <ChampLieu commandeId={commandeId} article={article} erreur={erreur} />
    </>
  );
}

/** Champs affichés selon les choix : un refus porté par un champ masqué est annoncé en alerte. */
function champsVisibles(choix: Choix): readonly string[] {
  return ["quantiteLivree", "peremptionLe", "numeroLot", "lieuStockageId",
    ...(choix.estConforme ? [] : ["motifRetourId", "quantiteRetournee"]),
    ...(choix.estSubstitue ? ["substitution.description", "substitution.prix", "substitution.articleId"] : [])];
}

/**
 * Constat d'un article (EF-39 à EF-41) : quantité livrée, qualité, retour, substitution (par un article du fournisseur, VF-91),
 * péremption, lot du fournisseur (VF-55) et lieu de stockage (VF-91), sur la version lue. Un article encore à constater reprend ce que l'avis du fournisseur annonce (VF-53) ; rien n'est envoyé avant
 * « Enregistrer ».
 */
export function ModaleConstat({ reception, article, motifs, proposition, onEnregistre, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const action = useActionReception(reception.commande.id);
  const [choix, setChoix] = useState<Choix>(() => choixInitial(article, proposition));
  const valeurs = initiales(article, proposition, (code) => t("approvisionnement.reception.avis.substitution", { code }));
  const [refusLocal, setRefusLocal] = useState<ErreurApi | null>(null);
  const erreur = refusLocal ?? action.error;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisie = lireSaisie(new FormData(evenement.currentTarget), choix);
    setRefusLocal(saisie instanceof ErreurApi ? saisie : null);
    if (saisie instanceof ErreurApi) return;
    action.mutate({ nature: "constat", denreeId: article.denreeId, saisie, version: reception.version }, { onSuccess: onEnregistre });
  };
  return (
    <ModaleDialogue titre={t("approvisionnement.reception.constat.titre", { denree: article.denree })} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate className="formulaire-constat">
        {proposition !== null && <MentionProposition proposition={proposition} />}
        <ChampsConstat commandeId={reception.commande.id} article={article} motifs={motifs} erreur={erreur} choix={choix} initiales={valeurs} onChoisir={setChoix} />
        {erreur !== null && <ErreursNonAffichees erreur={erreur} visibles={champsVisibles(choix)} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={action.isPending}>{t("approvisionnement.reception.constat.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
