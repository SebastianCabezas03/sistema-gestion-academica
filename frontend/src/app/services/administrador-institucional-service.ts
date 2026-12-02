import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface AdministradorInstitucional {
  id?: number;
  username: string;
  rol?: string;
  institucionId: number;
  institucionNombre?: string;
}

export interface CrearAdministradorRequest {
  username: string;
  password: string;
  institucionId: number;
}

@Injectable({
  providedIn: 'root'
})
export class AdministradorInstitucionalService {

  private apiUrl = 'http://localhost:8080/api/super-admin/administradores';

  constructor(private http: HttpClient) {}

  private obtenerHeaders(): HttpHeaders {
    const token = sessionStorage.getItem('token');

    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }

  crear(
    administrador: CrearAdministradorRequest
  ): Observable<AdministradorInstitucional> {
    return this.http.post<AdministradorInstitucional>(
      this.apiUrl,
      administrador,
      { headers: this.obtenerHeaders() }
    );
  }
}
