import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Calificaciones } from './calificaciones';

describe('Calificaciones por evaluación', () => {
  let http: HttpTestingController;
  let rolAnterior: string | null;
  beforeEach(() => {
    rolAnterior = sessionStorage.getItem('rol');
    TestBed.configureTestingModule({ imports: [Calificaciones], providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => {
    if (rolAnterior === null) sessionStorage.removeItem('rol');
    else sessionStorage.setItem('rol', rolAnterior);
    http.verify();
  });

  it('crea una evaluación y actualiza la misma calificación al corregirla', async () => {
    sessionStorage.setItem('rol', 'DOCENTE');
    const vista = TestBed.createComponent(Calificaciones);
    const pagina = vista.componentInstance;
    vista.detectChanges();
    http.expectOne('/api/docente/asistencia/mis-cursos').flush([{id: 3, nombreCurso: 'Historia'}]);
    await vista.whenStable();
    const seleccion = pagina.seleccionarCurso(3);
    http.expectOne('/api/evaluaciones/curso/3').flush([]);
    const alumno = {alumnoId: 4, nombreAlumno: 'Ana Prueba'};
    http.expectOne('/api/docente/asistencia/curso/3/alumnos').flush([alumno]);
    await seleccion;
    pagina.nombre = 'Práctica';
    pagina.fecha = '2026-10-20';
    const creacion = pagina.crearEvaluacion();
    http.expectOne('/api/evaluaciones').flush({id: 7, nombre: 'Práctica', fecha: pagina.fecha});
    await creacion;
    const primerGuardado = pagina.guardar(alumno, 0);
    const nueva = http.expectOne('/api/calificaciones');
    expect(nueva.request.body).toEqual({alumnoId: 4, evaluacionId: 7, nota: 0});
    nueva.flush({id: 9, alumnoId: 4, nota: 0});
    await primerGuardado;
    const correccion = pagina.guardar(alumno, 16.5);
    const edicion = http.expectOne('/api/calificaciones/9');
    expect(edicion.request.method).toBe('PUT');
    edicion.flush({id: 9, alumnoId: 4, nota: 16.5});
    await correccion;
    expect(pagina.porAlumno.get(4)?.nota).toBe(16.5);
  });

  it('muestra al alumno la evaluación, el curso y una nota de cero', async () => {
    sessionStorage.setItem('rol', 'ALUMNO');
    const vista = TestBed.createComponent(Calificaciones);
    vista.detectChanges();
    http.expectOne('/api/calificaciones/mis-calificaciones').flush([
      {id: 9, nombreCurso: 'Historia', nombreEvaluacion: 'Práctica', fechaEvaluacion: '2026-10-20', nota: 0}
    ]);
    await vista.whenStable();
    vista.detectChanges();
    const fila = vista.nativeElement.querySelector('tbody tr');
    expect(fila.cells[0].textContent).toContain('Historia');
    expect(fila.cells[1].textContent).toContain('Práctica');
    expect(fila.cells[3].textContent.trim()).toBe('0');
  });
});
