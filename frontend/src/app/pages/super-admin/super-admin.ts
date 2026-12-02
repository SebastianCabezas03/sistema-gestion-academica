
import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import {
  Institucion,
  InstitucionService
} from '../../services/institucion-service';

import {
  AdministradorInstitucionalService,
  CrearAdministradorRequest
} from '../../services/administrador-institucional-service';

type SeccionSuperAdmin =
  | 'resumen'
  | 'instituciones'
  | 'administradores'
  | 'configuracion';

@Component({
  selector: 'app-super-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './super-admin.html',
  styleUrl: './super-admin.css'
})
export class SuperAdmin implements OnInit {

  usuario = sessionStorage.getItem('usuario') || 'Super Admin';

  // Navegación del panel
  seccionActiva: SeccionSuperAdmin = 'instituciones';

  // Instituciones
  instituciones: Institucion[] = [];

  cargando = false;
  guardando = false;
  error = '';
  mensaje = '';

  mostrarFormulario = false;
  editando = false;

  institucionSeleccionada: number | null = null;

  formulario: Institucion = this.nuevaInstitucion();

  // Administradores institucionales
  guardandoAdministrador = false;

  errorAdministrador = '';
  mensajeAdministrador = '';

  formularioAdministrador = {
    username: '',
    password: '',
    institucionId: null as number | null
  };

  constructor(
    private router: Router,
    private institucionService: InstitucionService,
    private administradorService: AdministradorInstitucionalService
  ) {}

  ngOnInit(): void {
    this.listarInstituciones();
  }

  // ================================
  // NAVEGACIÓN DEL PANEL
  // ================================

  cambiarSeccion(seccion: SeccionSuperAdmin): void {

    this.seccionActiva = seccion;

    this.mensaje = '';
    this.error = '';

    this.mensajeAdministrador = '';
    this.errorAdministrador = '';

    this.cancelarFormulario();
    this.limpiarFormularioAdministrador();

    if (seccion === 'instituciones' || seccion === 'administradores') {
      this.listarInstituciones();
    }
  }

  // ================================
  // INSTITUCIONES
  // ================================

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

    const eraEdicion = this.editando;

    const operacion = eraEdicion && this.institucionSeleccionada !== null
      ? this.institucionService.actualizar(
          this.institucionSeleccionada,
          this.formulario
        )
      : this.institucionService.registrar(this.formulario);

    operacion.subscribe({

      next: () => {

        this.guardando = false;
        this.cancelarFormulario();

        this.mensaje = eraEdicion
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

        this.mensaje =
          `Institución ${nuevoEstado ? 'activada' : 'desactivada'} correctamente.`;

        this.listarInstituciones();
      },

      error: (err) => {

        console.error('Error al cambiar estado:', err);

        this.error =
          'No se pudo cambiar el estado de la institución.';
      }

    });
  }

  // ================================
  // ADMINISTRADORES INSTITUCIONALES
  // ================================

  limpiarFormularioAdministrador(): void {

    this.formularioAdministrador = {
      username: '',
      password: '',
      institucionId: null
    };
  }

  crearAdministrador(): void {

    const username = this.formularioAdministrador.username.trim();
    const password = this.formularioAdministrador.password;
    const institucionId = this.formularioAdministrador.institucionId;

    this.errorAdministrador = '';
    this.mensajeAdministrador = '';

    if (!username || !password || institucionId === null) {
      this.errorAdministrador =
        'Completa todos los campos para continuar.';
      return;
    }

    if (username.length < 4 || username.length > 100) {
      this.errorAdministrador =
        'El usuario debe tener entre 4 y 100 caracteres.';
      return;
    }

    if (!/^[a-zA-Z0-9._-]+$/.test(username)) {
      this.errorAdministrador =
        'El usuario contiene caracteres no permitidos.';
      return;
    }

    if (password.length < 12) {
      this.errorAdministrador =
        'La contraseña debe tener al menos 12 caracteres.';
      return;
    }

    const institucion = this.instituciones.find(
      i => i.id === institucionId
    );

    if (!institucion || !institucion.activa) {
      this.errorAdministrador =
        'Selecciona una institución activa.';
      return;
    }

    const request: CrearAdministradorRequest = {
      username,
      password,
      institucionId
    };

    this.guardandoAdministrador = true;

    this.administradorService.crear(request).subscribe({

      next: () => {

        this.guardandoAdministrador = false;

        this.mensajeAdministrador =
          'Administrador institucional creado correctamente.';

        this.limpiarFormularioAdministrador();
      },

      error: (err) => {

        console.error('Error al crear administrador:', err);

        this.guardandoAdministrador = false;

        this.errorAdministrador =
          err.error?.mensaje ||
          err.error?.error ||
          'No se pudo crear el administrador institucional.';
      }

    });
  }

  // ================================
  // SESIÓN
  // ================================

  cerrarSesion(): void {

    sessionStorage.clear();

    this.router.navigate(['/login']);
  }
}
