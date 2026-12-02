
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Institucion {
  id?: number;
  nombre: string;
  ruc?: string;
  direccion?: string;
  correo?: string;
  telefono?: string;
  activa?: boolean;
  fechaRegistro?: string;
}

@Injectable({
  providedIn: 'root'
})
export class InstitucionService {

  private apiUrl = 'http://localhost:8080/api/super-admin/instituciones';

  constructor(private http: HttpClient) {}

  private obtenerHeaders(): HttpHeaders {
    const token = sessionStorage.getItem('token');

    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }

  listar(): Observable<Institucion[]> {
    return this.http.get<Institucion[]>(
      this.apiUrl,
      { headers: this.obtenerHeaders() }
    );
  }

  buscar(id: number): Observable<Institucion> {
    return this.http.get<Institucion>(
      `${this.apiUrl}/${id}`,
      { headers: this.obtenerHeaders() }
    );
  }

  registrar(institucion: Institucion): Observable<Institucion> {
    return this.http.post<Institucion>(
      this.apiUrl,
      institucion,
      { headers: this.obtenerHeaders() }
    );
  }

  actualizar(
    id: number,
    institucion: Institucion
  ): Observable<Institucion> {
    return this.http.put<Institucion>(
      `${this.apiUrl}/${id}`,
      institucion,
      { headers: this.obtenerHeaders() }
    );
  }

  cambiarEstado(
    id: number,
    activa: boolean
  ): Observable<Institucion> {
    return this.http.patch<Institucion>(
      `${this.apiUrl}/${id}/estado`,
      { activa },
      { headers: this.obtenerHeaders() }
    );
  }
}
