
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login {

  username = '';
  password = '';
  mostrarPassword = false;
  cargando = false;
  error = '';

  private readonly apiUrl = 'http://localhost:8080/api/auth/login';

  constructor(
    private http: HttpClient,
    private router: Router
  ) {}

  alternarPassword(): void {
    this.mostrarPassword = !this.mostrarPassword;
  }

  iniciarSesion(): void {
    this.error = '';

    if (!this.username.trim() || !this.password) {
      this.error = 'Ingresa tu usuario y contraseña.';
      return;
    }

    this.cargando = true;

    this.http.post<{
      username: string;
      mensaje: string;
      rol: string;
      token: string;
    }>(
      this.apiUrl,
      {
        username: this.username.trim(),
        password: this.password
      }
    ).subscribe({

      next: (respuesta) => {
        this.cargando = false;

        // Validar los roles permitidos
        const rolesPermitidos = [
          'ADMIN',
          'DOCENTE',
          'ALUMNO',
          'SUPER_ADMIN'
        ];

        if (!rolesPermitidos.includes(respuesta.rol)) {
          this.error = 'Rol de usuario no reconocido.';
          return;
        }

        // Verificar que el servidor haya devuelto un token
        if (!respuesta.token) {
          this.error = 'El servidor no devolvió el token de autenticación.';
          return;
        }

        // Guardar los datos de sesión
        sessionStorage.setItem('usuario', respuesta.username);
        sessionStorage.setItem('rol', respuesta.rol);
        sessionStorage.setItem('token', respuesta.token);

        // Redireccionar según el rol
        switch (respuesta.rol) {

          case 'SUPER_ADMIN':
            this.router.navigate(['/super-admin']);
            break;

          case 'ADMIN':
            this.router.navigate(['/inicio']);
            break;

          case 'DOCENTE':
          case 'ALUMNO':
            this.router.navigate(['/mi-perfil']);
            break;

          default:
            this.error = 'No se pudo determinar el acceso del usuario.';
            sessionStorage.clear();
        }
      },

      error: (err) => {
        this.cargando = false;

        if (err.status === 401 || err.status === 403) {
          this.error = 'Usuario o contraseña incorrectos.';
        } else {
          this.error = 'No se pudo conectar con el servidor. Verifica que el backend esté iniciado.';
        }

        console.error('Error en el inicio de sesión:', err);
      }
    });
  }
}
