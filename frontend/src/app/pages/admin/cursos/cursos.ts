
import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Curso } from '../../../models/Curso';
import { CursoService } from '../../../services/curso-service';
import { DocenteService } from '../../../services/docentes';
import { HttpClient } from '@angular/common/http';

import { forkJoin, of } from 'rxjs';
import { map, catchError } from 'rxjs/operators';

@Component({
  selector: 'app-cursos',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cursos.html',
  styleUrl: './cursos.css'
})
export class CursosComponent implements OnInit {

  rol: string = sessionStorage.getItem('rol') || '';

  mostrarConfirmacionEliminar = false;
  cursoPendienteEliminar: number | null = null;

  get cursosConDocente(): number {
    return this.cursos.filter(c => c.idDocente != null).length;
  }

  get cursosSinDocente(): number {
    return this.cursos.filter(c => c.idDocente == null).length;
  }

  errorCursos = '';
  cursos: Curso[] = [];
  cursosDocente: any[] = [];

  cargandoCursosDocente = false;
  totalAlumnosDocente = 0;

  docentes: any[] = [];

  mostrarFormulario: boolean = false;

  cursoTemp: Curso = {
    id: 0,
    nombre: '',
    idDocente: null
  };

  idEditando: number | null = null;

  constructor(
    private cursoService: CursoService,
    private docenteService: DocenteService,
    private cdr: ChangeDetectorRef,
    private http: HttpClient
  ) {}

  ngOnInit(): void {

    const rol = sessionStorage.getItem('rol');

    if (rol === 'ALUMNO') {
      this.cargarMisCursos();
      return;
    }

    if (rol === 'ADMIN') {
      this.cargarCursos();
      this.cargarDocentes();
      return;
    }

    if (rol === 'DOCENTE') {
      this.cargarCursosDocente();
    }
  }

  cargarCursos(): void {
    this.cursoService.listar().subscribe({
      next: (data) => {
        this.cursos = data;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error al cargar cursos:', err);
        this.errorCursos = 'No se pudieron cargar los cursos.';
      }
    });
  }

  cargarMisCursos(): void {
    this.http.get<any[]>('/api/mis-cursos').subscribe({
      next: (data) => {
        this.cursos = data.map(curso => ({
          id: curso.id,
          nombre: curso.nombreCurso,
          idDocente: null,
          nombreDocente: curso.docente
        }));

        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error al cargar mis cursos:', err);
        this.errorCursos = 'No se pudieron cargar tus cursos.';
      }
    });
  }

  cargarCursosDocente(): void {
    this.cargandoCursosDocente = true;

    this.http.get<any[]>(
      'http://localhost:8080/api/docente/asistencia/mis-cursos'
    ).subscribe({
      next: (cursos) => {

        if (cursos.length === 0) {
          this.cursosDocente = [];
          this.totalAlumnosDocente = 0;
          this.cargandoCursosDocente = false;
          this.cdr.detectChanges();
          return;
        }

        const consultas = cursos.map(curso =>
          this.http.get<any[]>(
            `http://localhost:8080/api/docente/asistencia/curso/${curso.id}/alumnos`
          ).pipe(
            map(alumnos => ({
              id: curso.id,
              nombre: curso.nombreCurso,
              totalAlumnos: alumnos.length
            })),
            catchError(err => {
              console.error(
                'Error al consultar alumnos del curso:',
                err
              );

              return of({
                id: curso.id,
                nombre: curso.nombreCurso,
                totalAlumnos: 0
              });
            })
          )
        );

        forkJoin(consultas).subscribe({
          next: (resultado) => {
            this.cursosDocente = resultado;

            this.totalAlumnosDocente = resultado.reduce(
              (total, curso) => total + curso.totalAlumnos,
              0
            );

            this.cargandoCursosDocente = false;
            this.cdr.detectChanges();
          },
          error: (err) => {
            console.error('Error al cargar los cursos:', err);
            this.cargandoCursosDocente = false;
            this.cdr.detectChanges();
          }
        });
      },
      error: (err) => {
        console.error('Error al cargar los cursos asignados:', err);
        this.cargandoCursosDocente = false;
        this.cdr.detectChanges();
        this.errorCursos = 'No se pudieron cargar tus cursos.';
      }
    });
  }

  cargarDocentes(): void {
    this.docenteService.listar().subscribe({
      next: (data) => {
        this.docentes = data;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error al cargar docentes:', err);
      }
    });
  }

  obtenerNombreDocente(id: number | null): string {
    if (!id) {
      return 'Sin asignar';
    }

    const docente = this.docentes.find(d => d.id === id);

    if (!docente) {
      return 'Cargando...';
    }

    return `${docente.nombres} ${docente.apellidos}`;
  }

  obtenerEspecialidadDocente(idDocente: number | null): string {
    if (idDocente == null) {
      return '';
    }

    const docente = this.docentes.find(
      d => Number(d.id) === Number(idDocente)
    );

    return docente?.especialidad ?? 'Especialidad no registrada';
  }

  toggleFormulario(): void {
    this.mostrarFormulario = !this.mostrarFormulario;

    if (!this.mostrarFormulario) {
      this.limpiarFormulario();
    }
  }

  limpiarFormulario(): void {
    this.cursoTemp = {
      id: 0,
      nombre: '',
      idDocente: null
    };

    this.idEditando = null;
  }

  editarCurso(curso: Curso): void {
    this.cursoTemp = {
      id: curso.id,
      nombre: curso.nombre,
      idDocente: curso.idDocente
    };

    this.idEditando = curso.id;
    this.mostrarFormulario = true;
  }

  guardarCurso(): void {
    if (!this.cursoTemp.nombre.trim() || !this.cursoTemp.idDocente) {
      return;
    }

    const operacion = this.idEditando
      ? this.cursoService.actualizar(this.idEditando, this.cursoTemp)
      : this.cursoService.registrar(this.cursoTemp);

    operacion.subscribe({
      next: () => {
        this.cargarCursos();
        this.toggleFormulario();
      },
      error: (err) => {
        console.error('Error al guardar curso:', err);
        this.errorCursos =
          'No se pudo guardar el curso. Comprueba el nombre y el docente.';
      }
    });
  }

  eliminarCurso(id: number): void {
    this.cursoPendienteEliminar = id;
    this.mostrarConfirmacionEliminar = true;
  }

  cancelarEliminacion(): void {
    this.mostrarConfirmacionEliminar = false;
    this.cursoPendienteEliminar = null;
  }

  confirmarEliminacion(): void {
    const id = this.cursoPendienteEliminar;

    if (id === null) {
      return;
    }

    this.cursoService.eliminar(id).subscribe({
      next: () => {
        this.mostrarConfirmacionEliminar = false;
        this.cursoPendienteEliminar = null;
        this.cargarCursos();
      },
      error: (err) => {
        console.error('Error al eliminar curso:', err);
        this.mostrarConfirmacionEliminar = false;
        this.cursoPendienteEliminar = null;
        alert('No se pudo eliminar el curso. Inténtalo nuevamente.');
      }
    });
  }
}
