import { Component, OnInit, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { forkJoin, firstValueFrom } from 'rxjs';

interface Curso { id: number; nombre: string }
interface Rendimiento { nombreCurso: string; promedioGeneral: number; porcentajeAsistencia: number; totalCalificaciones: number }
interface Totales { totalAlumnos: number; totalDocentes: number; totalEvaluaciones: number; matriculasActivas: number }
interface Inscripcion { nombreAlumno: string; nombreCurso: string; fecha: string; estado: string }
interface Historial { matriculas: Inscripcion[]; asistencias: Inscripcion[]; resumen: {porcentajeAsistencia: number} }
interface Asistencia { nombreAlumno: string; asistencias: number; faltas: number; tardanzas: number; porcentajeAsistencia: number }

@Component({ selector: 'app-resumen', imports: [FormsModule], templateUrl: './resumen.html',
  styleUrl: '../calificaciones/calificaciones.css' })
export class Resumen implements OnInit {
  private http = inject(HttpClient);
  rol = sessionStorage.getItem('rol');
  totales?: Totales;
  general?: Rendimiento;
  rendimiento: Rendimiento[] = [];
  historial?: Historial;
  cursos: Curso[] = [];
  cursoId: number | null = null;
  inicio = '';
  fin = '';
  inscripciones: Inscripcion[] = [];
  asistencias: Asistencia[] = [];
  ocupado = false;
  consultado = false;
  error = '';

  async ngOnInit() {
    this.ocupado = true;
    try {
      if (this.rol === 'ALUMNO') {
        this.historial = await firstValueFrom(this.http.get<Historial>('/api/alumnos/mi-historial'));
      } else if (this.rol === 'ADMIN') {
        const datos = await firstValueFrom(forkJoin({
          totales: this.http.get<Totales>('/api/dashboard/estadisticas'),
          general: this.http.get<Rendimiento>('/api/dashboard/rendimiento'),
          rendimiento: this.http.get<Rendimiento[]>('/api/dashboard/rendimiento/cursos'),
          cursos: this.http.get<Curso[]>('/api/cursos')
        }));
        Object.assign(this, datos);
      } else if (this.rol === 'DOCENTE') {
        const cursos = await firstValueFrom(this.http.get<{id: number; nombreCurso: string}[]>('/api/docente/asistencia/mis-cursos'));
        this.cursos = cursos.map(c => ({id: c.id, nombre: c.nombreCurso}));
      }
    } catch { this.error = 'No se pudo cargar el resumen académico.'; }
    finally { this.ocupado = false; }
  }

  async consultar() {
    if (!this.cursoId || this.ocupado) return;
    this.error = '';
    this.consultado = false;
    this.ocupado = true;
    try {
      const url = '/api/reportes/asistencias/curso/' + this.cursoId;
      const asistencia = this.inicio && this.fin
        ? this.http.get<{alumnos: Asistencia[]}>(url + '/periodo', {params: {fechaInicio: this.inicio, fechaFin: this.fin}})
        : this.http.get<{alumnos: Asistencia[]}>(url);
      const datos = await firstValueFrom(forkJoin({
        asistencia, matriculas: this.http.get<{matriculas: Inscripcion[]}>('/api/reportes/matriculas/curso/' + this.cursoId)
      }));
      this.asistencias = datos.asistencia.alumnos;
      this.inscripciones = datos.matriculas.matriculas;
      this.consultado = true;
    } catch { this.error = 'No se pudo consultar el reporte del curso.'; }
    finally { this.ocupado = false; }
  }
}
