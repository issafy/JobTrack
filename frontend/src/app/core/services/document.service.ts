import { inject, Injectable, signal } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { DEMO_DOCUMENTS } from '../demo-data';
import { DocumentPdf, TypeDocument } from '../models';
import { aujourdhuiIso, TAILLE_MAX_DOCUMENT } from '../regles';
import { CandidatureService } from './candidature.service';

/**
 * API : GET/POST /api/documents, GET /api/documents/{id}/fichier, DELETE /api/documents/{id}
 * Envoi : FormData (multipart) avec le fichier, le nom et le type.
 * Téléchargement : HttpClient avec responseType 'blob' (un simple lien n'enverrait pas le JWT).
 */
@Injectable({ providedIn: 'root' })
export class DocumentService {
  private readonly candidatureService = inject(CandidatureService);

  readonly documents = signal<DocumentPdf[]>(structuredClone(DEMO_DOCUMENTS));
  private nextId = 100;

  parId(id: number | null): DocumentPdf | undefined {
    return id == null ? undefined : this.documents().find((d) => d.id === id);
  }

  parType(type: TypeDocument): DocumentPdf[] {
    return this.documents().filter((d) => d.type === type);
  }

  nombreUtilisations(id: number): number {
    return this.candidatureService
      .candidatures()
      .filter((c) => c.cvId === id || c.lettreId === id).length;
  }

  /** Renvoie un message d'erreur si le fichier ne respecte pas les règles, sinon null. */
  verifierFichier(fichier: File): string | null {
    const estPdf = fichier.type === 'application/pdf' || fichier.name.toLowerCase().endsWith('.pdf');
    if (!estPdf) return `« ${fichier.name} » n'est pas un PDF.`;
    if (fichier.size > TAILLE_MAX_DOCUMENT) {
      const mo = (fichier.size / 1024 / 1024).toFixed(1).replace('.', ',');
      return `« ${fichier.name} » fait ${mo} Mo : la limite est de 5 Mo.`;
    }
    return null;
  }

  importer(fichier: File, nom: string, type: TypeDocument): Observable<DocumentPdf> {
    const erreur = this.verifierFichier(fichier);
    if (erreur) return throwError(() => new Error(erreur));
    const d: DocumentPdf = {
      id: this.nextId++,
      nom,
      type,
      cheminFichier: fichier.name,
      dateAjout: aujourdhuiIso(),
      taille: fichier.size,
    };
    this.documents.update((list) => [d, ...list]);
    return of(d);
  }

  /** Démo : rien à télécharger. Avec l'API, récupérer le blob puis déclencher le téléchargement. */
  telecharger(id: number): Observable<Blob | null> {
    return of(null);
  }

  /** Supprime le document et retire le lien dans les candidatures qui l'utilisaient. */
  supprimer(id: number): Observable<void> {
    this.documents.update((list) => list.filter((d) => d.id !== id));
    this.candidatureService.candidatures.update((list) =>
      list.map((c) => ({
        ...c,
        cvId: c.cvId === id ? null : c.cvId,
        lettreId: c.lettreId === id ? null : c.lettreId,
      })),
    );
    return of(undefined);
  }
}
