import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { AsistenciaService } from '../../services/asistencia-service';

@Component({
  selector: 'app-registro-asistencia',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './registro-asistencia.html',
  styleUrl: './registro-asistencia.css'
})
export class RegistroAsistenciaComponent implements OnInit {

  cursos: any[] = [];
  alumnos: any[] = [];

  cursoSeleccionado: number | null = null;
  fecha: string = new Date().toLocaleDateString('en-CA');

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';

  constructor(
    private asistenciaService: AsistenciaService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarCursos();
  }

  cargarCursos(): void {
    this.asistenciaService.obtenerMisCursos().subscribe({
      next: (data) => {
        this.cursos = data;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error al cargar cursos:', err);
        this.error = 'No se pudieron cargar tus cursos.';
        this.cdr.detectChanges();
      }
    });
  }

  seleccionarCurso(): void {
    if (!this.cursoSeleccionado) {
      this.alumnos = [];
      return;
    }

    this.cargando = true;
    this.error = '';
    this.mensaje = '';

    this.asistenciaService
      .obtenerAlumnosDelCurso(this.cursoSeleccionado)
      .subscribe({
        next: (data) => {
          this.alumnos = data.map(alumno => ({
            ...alumno,
            estado: 'ASISTIO'
          }));

          this.cargando = false;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Error al cargar alumnos:', err);
          this.error = 'No se pudieron cargar los alumnos.';
          this.cargando = false;
          this.cdr.detectChanges();
        }
      });
  }

  guardarAsistencia(): void {
    if (!this.cursoSeleccionado || !this.fecha || this.alumnos.length === 0) {
      return;
    }

    this.guardando = true;
    this.error = '';
    this.mensaje = '';

    const detalles = this.alumnos.map(({ alumnoId, estado }) => ({ alumnoId, estado }));
    this.asistenciaService.registrarLote(this.cursoSeleccionado, this.fecha, detalles).subscribe({
      next: () => {
        this.mensaje = 'Asistencia registrada correctamente.';
        this.guardando = false;
        this.cdr.detectChanges();
      },
      error: err => {
        this.error = err.status === 409 ? 'Ya existe asistencia para esta fecha. Revisa el reporte del curso.' : 'No se pudo guardar la asistencia.';
        this.guardando = false;
        this.cdr.detectChanges();
      }
    });
  }
}
