import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AdminService } from './admin.service';

describe('AdminService', () => {
  let service: AdminService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AdminService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('valide un ingrédient proposé par le chemin propre à son type', () => {
    service.decide({ type: 'INGREDIENT', id: 7, name: 'Miel', symbol: null }, 'APPROVED').subscribe();
    const request = http.expectOne('/api/v1/admin/ingredients/7/decision');
    expect(request.request.body).toEqual({ decision: 'APPROVED' });
    request.flush(null);
  });

  it('refuse une unité proposée', () => {
    service.decide({ type: 'UNIT', id: 3, name: 'pot', symbol: 'pot' }, 'REJECTED').subscribe();
    const request = http.expectOne('/api/v1/admin/units/3/decision');
    expect(request.request.body).toEqual({ decision: 'REJECTED' });
    request.flush(null);
  });

  it('suspend un compte puis programme sa suppression', () => {
    service.setUserStatus('u1', 'DISABLED').subscribe();
    const suspend = http.expectOne('/api/v1/admin/users/u1/status');
    expect(suspend.request.body).toEqual({ status: 'DISABLED' });
    suspend.flush(null);

    service.scheduleUserDeletion('u1').subscribe();
    const remove = http.expectOne('/api/v1/admin/users/u1');
    expect(remove.request.method).toBe('DELETE');
    remove.flush(null);
  });
});
