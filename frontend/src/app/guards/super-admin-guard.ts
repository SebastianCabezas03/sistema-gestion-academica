
import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';

export const superAdminGuard: CanActivateFn = () => {
  const router = inject(Router);

  const usuario = sessionStorage.getItem('usuario');
  const rol = sessionStorage.getItem('rol');
  const token = sessionStorage.getItem('token');

  if (usuario && token && rol === 'SUPER_ADMIN') {
    return true;
  }

  if (usuario && token) {
    return router.createUrlTree(['/inicio']);
  }

  return router.createUrlTree(['/login']);
};
