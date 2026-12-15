import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API, PageReponse, traduireErreur } from '../api';
import { EtudiantDetail, EtudiantResume, StatistiquesGlobales } from '../models';

/** Endpoints du super admin (lecture seule) : GET /api/admin/** */
@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  /** Une page d'étudiants (recherche sur nom, prénom, email). page commence à 0. */
  etudiants(q: string, page: number, taille = 10): Observable<PageReponse<EtudiantResume>> {
    const params: Record<string, string | number> = { page, size: taille, sort: 'nom,asc' };
    if (q.trim()) params['q'] = q.trim();
    return this.http.get<PageReponse<EtudiantResume>>(`${API}/admin/etudiants`, { params }).pipe(traduireErreur());
  }

  etudiant(id: number): Observable<EtudiantDetail> {
    return this.http.get<EtudiantDetail>(`${API}/admin/etudiants/${id}`).pipe(traduireErreur());
  }

  statistiques(): Observable<StatistiquesGlobales> {
    return this.http.get<StatistiquesGlobales>(`${API}/admin/statistiques`).pipe(traduireErreur());
  }
}
