import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

const URL_OF_PHOTO = '/api/knowledge/profile/photo';
const SIDE = 256;

/** Read through HttpClient because an img element cannot send the key. */
@Injectable({ providedIn: 'root' })
export class Photo {
  readonly url = signal('');
  private readonly http = inject(HttpClient);

  load(): void {
    this.show(null);
    this.http.get(URL_OF_PHOTO, { responseType: 'blob' }).subscribe({ next: (blob) => this.show(blob), error: () => this.show(null) });
  }

  save(photo: Blob): Observable<unknown> {
    return this.http.put(URL_OF_PHOTO, photo, { headers: { 'Content-Type': photo.type } }).pipe(tap(() => this.show(photo)));
  }

  remove(): Observable<unknown> {
    return this.http.delete(URL_OF_PHOTO).pipe(tap(() => this.show(null)));
  }

  private show(blob: Blob | null): void {
    URL.revokeObjectURL(this.url());
    this.url.set(blob?.size ? URL.createObjectURL(blob) : '');
  }
}

/** The center of the image as a small square. Drawing it again also drops the location kept in photos of phones. */
export async function square(file: File): Promise<Blob> {
  const image = await createImageBitmap(file);
  const side = Math.min(image.width, image.height);
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = SIDE;
  const context = canvas.getContext('2d')!;
  context.fillStyle = '#fff';
  context.fillRect(0, 0, SIDE, SIDE);
  context.drawImage(image, (image.width - side) / 2, (image.height - side) / 2, side, side, 0, 0, SIDE, SIDE);
  return new Promise((resolve, reject) =>
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('Image not converted'))), 'image/jpeg', 0.88));
}
