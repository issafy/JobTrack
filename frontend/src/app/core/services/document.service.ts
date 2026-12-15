import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { map, Observable, switchMap, tap, throwError } from 'rxjs';
import { API, traduireErreur } from '../api';
import { DocumentPdf, TypeDocument } from '../models';
import { TAILLE_MAX_DOCUMENT } from '../regles';
import { CandidatureService } from './candidature.service';

/**
 * API : GET/POST /api/documents, GET /api/documents/{id}/fichier, DELETE /api/documents/{id}
 * Envoi : FormData (multipart) avec le fichier, le nom et le type.
 * Téléchargement : HttpClient avec responseType 'blob' (un simple lien n'enverrait pas le JWT).
 */
@Injectable({ providedIn: 'root' })
export class DocumentService {
  private readonly http = inject(HttpClient);
  private readonly candidatureService = inject(CandidatureService);

  readonly documents = signal<DocumentPdf[]>([]);

  /** GET /api/documents */
  charger(): Observable<void> {
    return this.http.get<DocumentPdf[]>(`${API}/documents`).pipe(
      tap((liste) => this.documents.set(liste)),
      map(() => undefined),
      traduireErreur(),
    );
  }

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

  /**
   * Contrôle rapide avant l'envoi (confort). Le serveur refait toujours ses propres contrôles :
   * contenu réel du PDF et taille maximale.
   */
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
    const formulaire = new FormData();
    formulaire.append('fichier', fichier);
    formulaire.append('type', type);
    formulaire.append('nom', nom);
    return this.http.post<DocumentPdf>(`${API}/documents`, formulaire).pipe(
      tap((d) => this.documents.update((liste) => [d, ...liste])),
      traduireErreur(),
    );
  }

  /** Renvoie le PDF ; le jeton est ajouté par l'intercepteur. */
  telecharger(id: number): Observable<Blob> {
    return this.http.get(`${API}/documents/${id}/fichier`, { responseType: 'blob' }).pipe(traduireErreur());
  }

  /** Le serveur retire le lien dans les candidatures qui l'utilisaient : on les recharge. */
  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/documents/${id}`).pipe(
      tap(() => this.documents.update((liste) => liste.filter((d) => d.id !== id))),
      switchMap(() => this.candidatureService.rafraichir()),
      traduireErreur(),
    );
  }
}
