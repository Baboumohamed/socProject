import { Component, OnInit, inject, signal } from '@angular/core';
import { switchMap } from 'rxjs';
import { DocumentMetadata, GarageProfile } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-garage-documents',
  standalone: true,
  imports: [LoadingComponent],
  template: `
    <div class="stack">
      <h2>Garage Compliance Documents</h2>
      <div class="card row-between">
        <span>Upload business license, insurance, or calibration certificate (PDF / PNG / JPEG / WEBP).</span>
        <label class="primary-button" style="cursor:pointer">
          Upload &amp; attach
          <input type="file" hidden accept="application/pdf,image/png,image/jpeg,image/webp" (change)="upload($event)">
        </label>
      </div>

      @if (loading()) {
        <app-loading label="Loading documents…" />
      } @else if (!docs().length) {
        <div class="empty-state">No uploaded documents yet.</div>
      } @else {
        @for (d of docs(); track d.id) {
          <div class="card row-between">
            <div>
              <strong>{{ d.originalFilename }}</strong>
              <div class="muted">{{ d.mimeType }} · {{ d.sizeBytes }} bytes · {{ d.category }}</div>
            </div>
            <div class="row-actions">
              <button class="text-button" type="button" (click)="openSigned(d.id)">Download</button>
              <button class="text-button text-danger" type="button" (click)="remove(d.id)">Delete</button>
            </div>
          </div>
        }
      }
    </div>
  `,
})
export class GarageDocumentsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly docs = signal<DocumentMetadata[]>([]);
  readonly garage = signal<GarageProfile | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getMyGarage().subscribe({ next: (g) => this.garage.set(g), error: () => {} });
    this.api.getMyDocuments().subscribe({
      next: (list) => {
        this.docs.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  upload(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.api.uploadDocument(file, 'GARAGE_LICENSE').pipe(
      switchMap((doc) => this.garage() ? this.api.attachGarageDocument(doc.id, 'LICENSE') : [doc])
    ).subscribe({
      next: () => {
        this.toast.success('Document uploaded.');
        this.load();
      },
    });
    input.value = '';
  }

  openSigned(id: string): void {
    this.api.getSignedDocumentUrl(id).subscribe({
      next: ({ url }) => window.open(url, '_blank', 'noopener'),
    });
  }

  remove(id: string): void {
    this.api.deleteDocument(id).subscribe({
      next: () => {
        this.toast.success('Document deleted.');
        this.load();
      },
    });
  }
}
