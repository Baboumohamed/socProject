export type UserRole = 'BUYER' | 'SELLER' | 'GARAGE' | 'ADMIN';

export interface UserAccount {
  id: number;
  email: string;
  role: UserRole;
  fullName?: string | null;
  phone?: string | null;
  enabled: boolean;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  refreshToken?: string;
  user: UserAccount;
}

export interface VehicleImage {
  documentId: string;
  displayOrder: number;
}

export interface Vehicle {
  id: number;
  make: string;
  model: string;
  manufacturingYear: number;
  registrationNumber: string;
  vin?: string | null;
  mileage: number;
  fuelType: string;
  transmission: string;
  location: string;
  latitude: number;
  longitude: number;
  additionalInfo?: string | null;
  color?: string | null;
  ownersCount?: number;
  accidentFree?: boolean;
  accidentDescription?: string | null;
  conditionNotes?: string | null;
  images?: VehicleImage[];
}

export interface PublicImageDto {
  id: number;
  url: string;
  main: boolean;
}

export interface PublicListingSummary {
  id: number;
  vehicleId: number;
  title: string;
  make: string;
  model: string;
  year: number;
  mileage: number;
  fuelType: string;
  transmission: string;
  city: string;
  askingPrice: number;
  currency: string;
  accidentFree: boolean;
  mainImageUrl?: string | null;
  status: 'AVAILABLE' | 'RESERVED' | 'SOLD' | 'WITHDRAWN';
  createdAt: string;
}

export interface PublicListingDetail {
  id: number;
  vehicleId: number;
  title: string;
  description: string;
  make: string;
  model: string;
  year: number;
  mileage: number;
  fuelType: string;
  transmission: string;
  color?: string | null;
  ownersCount: number;
  accidentFree: boolean;
  accidentDescription?: string | null;
  conditionNotes?: string | null;
  vin?: string | null;
  city: string;
  latitude: number;
  longitude: number;
  askingPrice: number;
  currency: string;
  status: string;
  createdAt: string;
  sellerName: string;
  contactPhone?: string | null;
  contactEmail?: string | null;
  showEmail: boolean;
  images: PublicImageDto[];
  inspectedByAutoInspect: boolean;
  latestReportTicketId?: number | null;
}

export interface Listing {
  id: number;
  vehicleId: number;
  title?: string;
  make: string;
  model: string;
  year: number;
  mileage: number;
  fuelType: string;
  transmission: string;
  location: string;
  city?: string;
  latitude: number;
  longitude: number;
  askingPrice: number;
  currency: string;
  description: string;
  status: 'AVAILABLE' | 'RESERVED' | 'SOLD' | 'WITHDRAWN';
  createdAt: string;
  photoDocumentIds?: string[];
  additionalInfo?: string | null;
  accidentFree?: boolean;
  mainImageUrl?: string | null;
  contactPhone?: string | null;
  showEmail?: boolean;
}

export interface Inquiry {
  id: number;
  listingId: number;
  make: string;
  model: string;
  message: string;
  status: 'NEW' | 'ACCEPTED' | 'DECLINED' | 'CANCELLED';
  buyerEmail?: string | null;
}

export interface InspectionPackage {
  id: number;
  code: string;
  name: string;
  description: string;
  price: number;
  estimatedMinutes: number;
  active?: boolean;
}

export interface NearbyGarage {
  id: number;
  name: string;
  address: string;
  phone: string;
  latitude: number;
  longitude: number;
  distanceKm: number;
  servicesOffered?: string | null;
  averageRating?: number | null;
  reviewCount?: number | null;
}

export interface GarageProfile {
  id: number;
  name: string;
  address: string;
  phone: string;
  latitude: number;
  longitude: number;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';
  businessRegNumber?: string | null;
  servicesOffered?: string | null;
  equipmentInfo?: string | null;
  workingHours?: string | null;
  reviewNotes?: string | null;
  documents?: { documentId: string; docType: string }[];
  averageRating?: number | null;
  reviewCount?: number | null;
}

export interface GarageScheduleSlot {
  dayOfWeek: number;
  startTime: string;
  endTime: string;
  slotDurationMinutes: number;
  active: boolean;
}

export interface GarageAvailabilityException {
  id: number;
  exceptionDate: string;
  closed: boolean;
  startTime?: string | null;
  endTime?: string | null;
  reason?: string | null;
}

export interface AvailableSlot {
  start: string;
  end: string;
  available: boolean;
}

export interface Booking {
  id: number;
  version: number;
  buyerId: number;
  vehicleId: number;
  make: string;
  model: string;
  listingId?: number | null;
  packageCode: string;
  packageName: string;
  garageId: number;
  garageName: string;
  preferredAt: string;
  status: string;
  sellerConfirmed: boolean;
  mechanicName?: string | null;
  createdAt: string;
}

export interface InspectionCategory {
  code: string;
  label: string;
}

export type ConditionRating = 'GOOD' | 'FAIR' | 'POOR' | 'CRITICAL' | 'NOT_APPLICABLE';
export type OverallVerdict = 'PASS' | 'PASS_WITH_ADVISORIES' | 'FAIL';

export interface InspectionFinding {
  id?: number;
  categoryCode: string;
  categoryLabel?: string;
  conditionRating: ConditionRating;
  description?: string | null;
  observations?: string | null;
  recommendations?: string | null;
  photoDocId?: string | null;
}

export interface ReportAmendment {
  id: number;
  amendedByEmail: string;
  reason: string;
  previousVerdict: string;
  newVerdict: string;
  changesSummary: string;
  createdAt: string;
}

export interface InspectionReport {
  id: number;
  ticketId: number;
  garageId: number;
  garageName: string;
  vehicleId: number;
  inspectorName?: string | null;
  overallVerdict: OverallVerdict;
  summary?: string | null;
  defectsSummary?: string | null;
  safetyConcerns?: string | null;
  estimatedRepairCost?: number | null;
  recommendations?: string | null;
  status: 'DRAFT' | 'SUBMITTED';
  submittedAt?: string | null;
  createdAt: string;
  findings: InspectionFinding[];
  amendments: ReportAmendment[];
}

export interface ReviewItem {
  id: number;
  ticketId: number;
  garageId: number;
  buyerName: string;
  rating: number;
  comment?: string | null;
  createdAt: string;
}

export interface GarageReviewsResponse {
  garageId: number;
  totalReviews: number;
  averageRating: number;
  reviews: ReviewItem[];
}

export interface DocumentMetadata {
  id: string;
  ownerId: number;
  originalFilename: string;
  mimeType: string;
  sizeBytes: number;
  sha256: string;
  category: string;
  createdAt: string;
}

export interface NotificationItem {
  id: number;
  userId: number;
  eventId?: string | null;
  ticketId?: number | null;
  type: string;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}

export interface NotificationListResponse {
  unreadCount: number;
  items: NotificationItem[];
}

export interface AdminAnalytics {
  totalUsers: number;
  usersByRole: Record<string, number>;
  totalGarages: number;
  garagesByStatus: Record<string, number>;
  totalVehicles: number;
  totalListings: number;
  listingsByStatus: Record<string, number>;
  totalBookings: number;
  bookingsByStatus: Record<string, number>;
  submittedReports: number;
  reportsByVerdict: Record<string, number>;
  totalReviews: number;
  averageRating: number;
}

export interface AuditLogEntry {
  id: number;
  actorId?: number | null;
  actorEmail?: string | null;
  actorRole?: string | null;
  action: string;
  entityType: string;
  entityId: string;
  details?: string | null;
  correlationId?: string | null;
  createdAt: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

