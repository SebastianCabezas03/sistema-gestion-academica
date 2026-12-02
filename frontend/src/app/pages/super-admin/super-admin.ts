
import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import {
  Institucion,
  InstitucionService
} from '../../services/institucion-service';

@Component({
  selector: 'app-super-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './super-admin.html',
  styleUrl: './super-admin.css'
})
export class SuperAdmin implements OnInit {

  usuario = sessionStorage.getItem('usuario') || 'Super Admin';

  instituciones: Institucion[] = [];

  cargando = false;
  guardando = false;
  error = '';
  mensaje = '';

  mostrarFormulario = false;
  editando = false;

  institucionSeleccionada: number | null = null;

  formulario: Institucion = this.nuevaInstitucion();

  constructor(
    private router: Router,
    private institucionService: InstitucionService
  ) {}

  ngOnInit(): void {
    this.listarInstituciones();
  }

  nuevaInstitucion(): Institucion {
    return {
      nombre: '',
      ruc: '',
      direccion: '',
      correo: '',
      telefono: '',
      activa: true
    };
  }

  listarInstituciones(): void {
    this.cargando = true;
    this.error = '';

    this.institucionService.listar().subscribe({
      next: (datos) => {
        this.instituciones = datos;
        this.cargando = false;
      },
      error: (err) => {
        console.error('Error al listar instituciones:', err);
        this.error = 'No se pudieron cargar las instituciones.';
        this.cargando = false;
      }
    });
  }

  get totalInstituciones(): number {
    return this.instituciones.length;
  }

  get institucionesActivas(): number {
    return this.instituciones.filter(i => i.activa).length;
  }

  get institucionesInactivas(): number {
    return this.instituciones.filter(i => !i.activa).length;
  }

  abrirFormulario(): void {
    this.formulario = this.nuevaInstitucion();
    this.institucionSeleccionada = null;
    this.editando = false;
    this.mostrarFormulario = true;
    this.mensaje = '';
    this.error = '';
  }

  editarInstitucion(institucion: Institucion): void {
    this.formulario = { ...institucion };
    this.institucionSeleccionada = institucion.id ?? null;
    this.editando = true;
    this.mostrarFormulario = true;
    this.mensaje = '';
    this.error = '';
  }

  cancelarFormulario(): void {
    this.mostrarFormulario = false;
    this.formulario = this.nuevaInstitucion();
    this.institucionSeleccionada = null;
    this.editando = false;
  }

  guardarInstitucion(): void {
    if (!this.formulario.nombre.trim()) {
      this.error = 'El nombre de la institución es obligatorio.';
      return;
    }

    this.guardando = true;
    this.error = '';
    this.mensaje = '';

    const operacion = this.editando && this.institucionSeleccionada !== null
      ? this.institucionService.actualizar(
          this.institucionSeleccionada,
          this.formulario
        )
      : this.institucionService.registrar(this.formulario);

    operacion.subscribe({
      next: () => {
        this.guardando = false;
        this.cancelarFormulario();
        this.mensaje = this.editando
          ? 'Institución actualizada correctamente.'
          : 'Institución registrada correctamente.';

        this.listarInstituciones();
      },
      error: (err) => {
        console.error('Error al guardar institución:', err);
        this.guardando = false;
        this.error = err.error?.mensaje ||
          'No se pudo guardar la institución.';
      }
    });
  }

  cambiarEstado(institucion: Institucion): void {
    if (!institucion.id) {
      return;
    }

    const nuevoEstado = !institucion.activa;

    const accion = nuevoEstado ? 'activar' : 'desactivar';

    const confirmado = confirm(
      `¿Estás seguro de ${accion} la institución ${institucion.nombre}?`
    );

    if (!confirmado) {
      return;
    }

    this.institucionService.cambiarEstado(
      institucion.id,
      nuevoEstado
    ).subscribe({
      next: () => {
        this.mensaje = `Institución ${nuevoEstado ? 'activada' : 'desactivada'} correctamente.`;
        this.listarInstituciones();
      },
      error: (err) => {
        console.error('Error al cambiar estado:', err);
        this.error = 'No se pudo cambiar el estado de la institución.';
      }
    });
  }

  cerrarSesion(): void {
    sessionStorage.clear();
    this.router.navigate(['/login']);
  }
}
