import { Component, OnInit, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { firstValueFrom, forkJoin } from 'rxjs';

interface Curso { id: number; nombreCurso: string }
interface Evaluacion { id: number; nombre: string; fecha: string }
interface Alumno { alumnoId: number; nombreAlumno: string }
interface Nota { id: number; alumnoId: number; nombreEvaluacion: string; nombreCurso: string; fechaEvaluacion: string; nota: number }

@Component({
  selector: 'app-calificaciones', imports: [FormsModule],
  templateUrl: './calificaciones.html', styleUrl: './calificaciones.css'
})
export class Calificaciones implements OnInit {
  private http = inject(HttpClient);
  rol = sessionStorage.getItem('rol');
  cursos: Curso[] = [];
  evaluaciones: Evaluacion[] = [];
  alumnos: Alumno[] = [];
  notas: Nota[] = [];
  porAlumno = new Map<number, Nota>();
  cursoId: number | null = null;
  evaluacionId: number | null = null;
  nombre = '';
  fecha = '';
  ocupado = false;
  mensaje = '';
  error = '';

  ngOnInit() {
    return this.ejecutar(async () => {
      if (this.rol === 'ALUMNO') {
        this.notas = await firstValueFrom(this.http.get<Nota[]>('/api/calificaciones/mis-calificaciones'));
      } else if (this.rol === 'DOCENTE') {
        this.cursos = await firstValueFrom(this.http.get<Curso[]>('/api/docente/asistencia/mis-cursos'));
      }
    });
  }

  seleccionarCurso(id: number | null) {
    this.cursoId = id;
    this.evaluacionId = null;
    this.nombre = this.fecha = '';
    this.evaluaciones = [];
    this.alumnos = [];
    this.porAlumno.clear();
    return this.ejecutar(async () => {
      if (id === null) return;
      const datos = await firstValueFrom(forkJoin({
        evaluaciones: this.http.get<Evaluacion[]>('/api/evaluaciones/curso/' + id),
        alumnos: this.http.get<Alumno[]>('/api/docente/asistencia/curso/' + id + '/alumnos')
      }));
      this.evaluaciones = datos.evaluaciones;
      this.alumnos = datos.alumnos;
    });
  }

  crearEvaluacion() {
    return this.ejecutar(async () => {
      const creada = await firstValueFrom(this.http.post<Evaluacion>('/api/evaluaciones', {
        cursoId: this.cursoId, nombre: this.nombre.trim(), fecha: this.fecha
      }));
      this.evaluaciones = [...this.evaluaciones, creada];
      this.evaluacionId = creada.id;
      this.porAlumno.clear();
      this.nombre = this.fecha = '';
      this.mensaje = 'Evaluación creada.';
    });
  }

  seleccionarEvaluacion(id: number | null) {
    this.evaluacionId = null;
    this.porAlumno.clear();
    return this.ejecutar(async () => {
      if (id === null) return;
      const notas = await firstValueFrom(this.http.get<Nota[]>('/api/calificaciones/evaluacion/' + id));
      this.porAlumno = new Map(notas.map(n => [n.alumnoId, n]));
      this.evaluacionId = id;
    });
  }

  guardar(alumno: Alumno, nota: number) {
    return this.ejecutar(async () => {
      const previa = this.porAlumno.get(alumno.alumnoId);
      const solicitud = previa
        ? this.http.put<Nota>('/api/calificaciones/' + previa.id, { nota })
        : this.http.post<Nota>('/api/calificaciones', { evaluacionId: this.evaluacionId, alumnoId: alumno.alumnoId, nota });
      this.porAlumno.set(alumno.alumnoId, await firstValueFrom(solicitud));
      this.mensaje = 'Nota guardada para ' + alumno.nombreAlumno + '.';
    });
  }

  private async ejecutar(accion: () => Promise<void>) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.mensaje = this.error = '';
    try { await accion(); }
    catch { this.error = 'No se pudo completar la operación. Actualiza la selección y vuelve a intentarlo.'; }
    finally { this.ocupado = false; }
  }
}
