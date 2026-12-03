import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AdminAnalytics,
  AuditLogEntry,
  AvailableSlot,
  Booking,
  DocumentMetadata,
  GarageAvailabilityException,
  GarageProfile,
  GarageReviewsResponse,
  GarageScheduleSlot,
  Inquiry,
  InspectionCategory,
  InspectionPackage,
  InspectionReport,
  Listing,
  NearbyGarage,
  NotificationListResponse,
  PageResponse,
  PublicImageDto,
  PublicListingDetail,
  PublicListingSummary,
  ReviewItem,
  UserAccount,
  Vehicle,
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  getGatewayHealth(): Observable<{ status: string; components?: Record<string, unknown> }> {
    return this.http.get<{ status: string; components?: Record<string, unknown> }>('/actuator/health');
  }

  getPublicListings(filters: Record<string, string | number | boolean | undefined | null> = {}): Observable<PageResponse<PublicListingSummary>> {
    let params = new HttpParams().set('size', '24');
    for (const [k, v] of Object.entries(filters)) {
      if (v !== undefined && v !== null && String(v).trim() !== '') {
        params = params.set(k, String(v).trim());
      }
    }
    return this.http.get<PageResponse<PublicListingSummary>>('/api/public/listings', { params });
  }

  getPublicListingDetail(id: number): Observable<PublicListingDetail> {
    return this.http.get<PublicListingDetail>(`/api/public/listings/${id}`);
  }

  uploadListingImage(listingId: number, file: File, main = false): Observable<PublicImageDto> {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('main', String(main));
    return this.http.post<PublicImageDto>(`/api/listings/${listingId}/images`, fd);
  }

  setMainListingImage(listingId: number, imageId: number): Observable<unknown> {
    return this.http.patch(`/api/listings/${listingId}/images/${imageId}/main`, {});
  }

  deleteListingImage(listingId: number, imageId: number): Observable<void> {
    return this.http.delete<void>(`/api/listings/${listingId}/images/${imageId}`);
  }

  getListings(): Observable<Listing[]> {
    return this.http.get<Listing[]>('/api/listings');
  }

  searchListings(filters: Record<string, string | number | undefined | null>): Observable<PageResponse<Listing>> {
    let params = new HttpParams().set('size', '24');
    for (const [k, v] of Object.entries(filters)) {
      if (v !== undefined && v !== null && String(v).trim() !== '') {
        params = params.set(k, String(v).trim());
      }
    }
    return this.http.get<PageResponse<Listing>>('/api/listings/search', { params });
  }

  getListing(id: number): Observable<Listing> {
    return this.http.get<Listing>(`/api/listings/${id}`);
  }

  getPackages(): Observable<InspectionPackage[]> {
    return this.http.get<InspectionPackage[]>('/api/packages');
  }

  getNearbyGarages(latitude: number, longitude: number, radiusKm: number): Observable<NearbyGarage[]> {
    return this.http.get<NearbyGarage[]>('/api/garages/nearby', {
      params: { latitude, longitude, radiusKm },
    });
  }

  getGarageReviews(garageId: number): Observable<GarageReviewsResponse> {
    return this.http.get<GarageReviewsResponse>(`/api/garages/${garageId}/reviews`);
  }

  getAvailableSlots(garageId: number, date: string, packageId?: number): Observable<AvailableSlot[]> {
    const params: Record<string, string | number> = { date };
    if (packageId) params['packageId'] = packageId;
    return this.http.get<AvailableSlot[]>(`/api/garages/${garageId}/slots`, { params });
  }

  // Vehicles
  getVehicles(): Observable<Vehicle[]> {
    return this.http.get<Vehicle[]>('/api/vehicles');
  }

  createVehicle(payload: Partial<Vehicle>): Observable<Vehicle> {
    return this.http.post<Vehicle>('/api/vehicles', payload);
  }

  deleteVehicle(id: number): Observable<void> {
    return this.http.delete<void>(`/api/vehicles/${id}`);
  }

  attachVehicleImage(vehicleId: number, documentId: string, displayOrder = 0): Observable<unknown> {
    return this.http.post(`/api/vehicles/${vehicleId}/images`, { documentId, displayOrder });
  }

  // Seller listings & inquiries
  getSellerListings(): Observable<Listing[]> {
    return this.http.get<Listing[]>('/api/listings/mine');
  }

  createListing(payload: Record<string, unknown>): Observable<Listing> {
    return this.http.post<Listing>('/api/listings', payload);
  }

  updateListing(id: number, payload: Record<string, unknown>): Observable<Listing> {
    return this.http.put<Listing>(`/api/listings/${id}`, payload);
  }

  getBookingById(id: number): Observable<Booking> {
    return this.http.get<Booking>(`/api/bookings/${id}`);
  }

  updateListingStatus(id: number, status: string): Observable<Listing> {
    return this.http.patch<Listing>(`/api/listings/${id}/status`, { status });
  }

  deleteListing(id: number): Observable<void> {
    return this.http.delete<void>(`/api/listings/${id}`);
  }

  createInquiry(listingId: number, message: string): Observable<Inquiry> {
    return this.http.post<Inquiry>(`/api/listings/${listingId}/inquiries`, { message });
  }

  getBuyerInquiries(): Observable<Inquiry[]> {
    return this.http.get<Inquiry[]>('/api/inquiries/mine');
  }

  getSellerInquiries(): Observable<Inquiry[]> {
    return this.http.get<Inquiry[]>('/api/seller/inquiries');
  }

  respondSellerInquiry(id: number, status: 'ACCEPTED' | 'DECLINED'): Observable<Inquiry> {
    return this.http.patch<Inquiry>(`/api/seller/inquiries/${id}`, { status });
  }

  // Bookings
  createBooking(payload: Record<string, unknown>, useOrchestrator: boolean, idempotencyKey?: string): Observable<unknown> {
    if (useOrchestrator) {
      return this.http.post('/api/workflows/bookings', payload, {
        headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {},
      });
    }
    return this.http.post<Booking>('/api/bookings', payload);
  }

  getBuyerBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>('/api/bookings');
  }

  cancelBooking(id: number, reason = 'Cancelled by buyer'): Observable<Booking> {
    return this.http.post<Booking>(`/api/bookings/${id}/cancel`, { reason });
  }

  getSellerBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>('/api/seller/bookings');
  }

  confirmSellerBooking(id: number): Observable<Booking> {
    return this.http.post<Booking>(`/api/seller/bookings/${id}/confirm`, {});
  }

  rejectSellerBooking(id: number, reason = 'Unavailable'): Observable<Booking> {
    return this.http.post<Booking>(`/api/seller/bookings/${id}/reject`, { reason });
  }

  // Garage
  getMyGarage(): Observable<GarageProfile> {
    return this.http.get<GarageProfile>('/api/garages/mine');
  }

  applyGarage(payload: Record<string, unknown>): Observable<GarageProfile> {
    return this.http.post<GarageProfile>('/api/garages/applications', payload);
  }

  updateMyGarage(payload: Record<string, unknown>): Observable<GarageProfile> {
    return this.http.put<GarageProfile>('/api/garages/mine', payload);
  }

  getGarageSchedule(): Observable<GarageScheduleSlot[]> {
    return this.http.get<GarageScheduleSlot[]>('/api/garages/mine/availability');
  }

  updateGarageSchedule(schedules: GarageScheduleSlot[]): Observable<GarageScheduleSlot[]> {
    return this.http.put<GarageScheduleSlot[]>('/api/garages/mine/availability', { schedules });
  }

  getGarageExceptions(): Observable<GarageAvailabilityException[]> {
    return this.http.get<GarageAvailabilityException[]>('/api/garages/mine/exceptions');
  }

  addGarageException(payload: { exceptionDate: string; closed: boolean; reason?: string }): Observable<GarageAvailabilityException> {
    return this.http.post<GarageAvailabilityException>('/api/garages/mine/exceptions', payload);
  }

  deleteGarageException(id: number): Observable<void> {
    return this.http.delete<void>(`/api/garages/mine/exceptions/${id}`);
  }

  attachGarageDocument(documentId: string, docType: string): Observable<unknown> {
    return this.http.post('/api/garages/mine/documents', { documentId, docType });
  }

  removeGarageDocument(documentId: string): Observable<void> {
    return this.http.delete<void>(`/api/garages/mine/documents/${documentId}`);
  }

  getGarageBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>('/api/garage/bookings');
  }

  garageBookingAction(id: number, action: 'assign' | 'accept' | 'reject' | 'start' | 'complete', version?: number, body: Record<string, unknown> = {}): Observable<Booking> {
    const headers: Record<string, string> = version !== undefined ? { 'If-Match': `"v${version}"` } : {};
    return this.http.post<Booking>(`/api/garage/bookings/${id}/${action}`, body, { headers });
  }

  // Reports & Reviews
  getReportCategories(): Observable<InspectionCategory[]> {
    return this.http.get<InspectionCategory[]>('/api/reports/categories');
  }

  getReportByTicket(ticketId: number): Observable<InspectionReport> {
    return this.http.get<InspectionReport>(`/api/bookings/${ticketId}/report`);
  }

  saveReportDraft(ticketId: number, payload: Record<string, unknown>): Observable<InspectionReport> {
    return this.http.put<InspectionReport>(`/api/bookings/${ticketId}/report`, payload);
  }

  submitReport(ticketId: number): Observable<InspectionReport> {
    return this.http.post<InspectionReport>(`/api/bookings/${ticketId}/report/submit`, {});
  }

  amendReport(ticketId: number, payload: { reason: string; newVerdict?: string; changesSummary: string }): Observable<unknown> {
    return this.http.post(`/api/bookings/${ticketId}/report/amendments`, payload);
  }

  downloadReportPdf(ticketId: number): Observable<Blob> {
    return this.http.get(`/api/bookings/${ticketId}/report/pdf`, { responseType: 'blob' });
  }

  submitReview(ticketId: number, rating: number, comment: string): Observable<ReviewItem> {
    return this.http.post<ReviewItem>(`/api/bookings/${ticketId}/review`, { rating, comment });
  }

  // Documents
  uploadDocument(file: File, category = 'GENERAL'): Observable<DocumentMetadata> {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('category', category);
    return this.http.post<DocumentMetadata>('/api/documents', fd);
  }

  getMyDocuments(): Observable<DocumentMetadata[]> {
    return this.http.get<DocumentMetadata[]>('/api/documents');
  }

  getSignedDocumentUrl(id: string): Observable<{ url: string; expiresAt: string }> {
    return this.http.post<{ url: string; expiresAt: string }>(`/api/documents/${id}/signed-url`, {});
  }

  deleteDocument(id: string): Observable<void> {
    return this.http.delete<void>(`/api/documents/${id}`);
  }

  // Notifications
  getNotifications(): Observable<NotificationListResponse> {
    return this.http.get<NotificationListResponse>('/api/notifications');
  }

  markNotificationRead(id: number): Observable<unknown> {
    return this.http.post(`/api/notifications/${id}/read`, {});
  }

  markAllNotificationsRead(): Observable<unknown> {
    return this.http.post('/api/notifications/read-all', {});
  }

  createStreamTicket(): Observable<{ ticket: string }> {
    return this.http.post<{ ticket: string }>('/api/notifications/stream-ticket', {});
  }

  // Admin
  getAdminGarages(status?: string): Observable<GarageProfile[]> {
    const params: Record<string, string> = status ? { status } : {};
    return this.http.get<GarageProfile[]>('/api/admin/garages', { params });
  }

  updateGarageStatus(id: number, status: string, reviewNotes: string): Observable<GarageProfile> {
    return this.http.patch<GarageProfile>(`/api/admin/garages/${id}/status`, { status, reviewNotes });
  }

  getAdminUsers(q = ''): Observable<PageResponse<UserAccount>> {
    const params: Record<string, string> = { size: '50' };
    if (q.trim()) params['q'] = q.trim();
    return this.http.get<PageResponse<UserAccount>>('/api/admin/users', { params });
  }

  toggleUserEnabled(id: number, enabled: boolean, reason = 'Admin action'): Observable<UserAccount> {
    return this.http.patch<UserAccount>(`/api/admin/users/${id}/enabled`, { enabled, reason });
  }

  getAdminPackages(): Observable<InspectionPackage[]> {
    return this.http.get<InspectionPackage[]>('/api/admin/packages');
  }

  createAdminPackage(payload: Record<string, unknown>): Observable<InspectionPackage> {
    return this.http.post<InspectionPackage>('/api/admin/packages', payload);
  }

  deactivateAdminPackage(id: number): Observable<void> {
    return this.http.delete<void>(`/api/admin/packages/${id}`);
  }

  getAdminAnalytics(): Observable<AdminAnalytics> {
    return this.http.get<AdminAnalytics>('/api/admin/analytics');
  }

  getAdminAuditLogs(action = ''): Observable<PageResponse<AuditLogEntry>> {
    const params: Record<string, string> = { size: '50' };
    if (action.trim()) params['action'] = action.trim();
    return this.http.get<PageResponse<AuditLogEntry>>('/api/admin/audit-logs', { params });
  }

  exportAuditLogsCsv(): Observable<Blob> {
    return this.http.get('/api/admin/audit-logs/export', { responseType: 'blob' });
  }
}

