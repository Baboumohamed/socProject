import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/cars/cars.page').then((m) => m.CarsPage),
  },
  {
    path: 'cars',
    redirectTo: '',
    pathMatch: 'full',
  },
  {
    path: 'cars/:id',
    loadComponent: () => import('./features/cars/listing-detail.page').then((m) => m.ListingDetailPage),
  },
  {
    path: 'garages',
    loadComponent: () => import('./features/garages/garages.page').then((m) => m.GaragesPage),
  },
  {
    path: 'how-it-works',
    loadComponent: () => import('./features/how-it-works/how-it-works.page').then((m) => m.HowItWorksPage),
  },
  {
    path: 'sell',
    canActivate: [roleGuard(['BUYER', 'SELLER'])],
    loadComponent: () => import('./features/sell/sell.page').then((m) => m.SellPage),
  },
  {
    path: 'book',
    canActivate: [authGuard],
    loadComponent: () => import('./features/book/book.page').then((m) => m.BookPage),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login.page').then((m) => m.LoginPage),
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register.page').then((m) => m.RegisterPage),
  },
  {
    path: 'report/:id',
    canActivate: [authGuard],
    loadComponent: () => import('./features/report/report.page').then((m) => m.ReportPage),
  },
  {
    path: 'forbidden',
    loadComponent: () => import('./features/not-found/forbidden.page').then((m) => m.ForbiddenPage),
  },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./features/dashboard/dashboard-shell.component').then((m) => m.DashboardShellComponent),
    children: [
      {
        path: 'tickets',
        canActivate: [roleGuard(['BUYER', 'SELLER', 'GARAGE'])],
        loadComponent: () => import('./features/dashboard/dashboard-tickets.component').then((m) => m.DashboardTicketsComponent),
      },
      {
        path: 'tickets/:id',
        canActivate: [roleGuard(['BUYER', 'SELLER', 'GARAGE'])],
        loadComponent: () => import('./features/dashboard/ticket-timeline.component').then((m) => m.TicketTimelineComponent),
      },
      {
        path: 'vehicles',
        canActivate: [roleGuard(['BUYER', 'SELLER'])],
        loadComponent: () => import('./features/dashboard/vehicles-manager.component').then((m) => m.VehiclesManagerComponent),
      },
      {
        path: 'reports',
        canActivate: [roleGuard(['BUYER', 'SELLER'])],
        loadComponent: () => import('./features/dashboard/buyer-reports.component').then((m) => m.BuyerReportsComponent),
      },
      {
        path: 'reviews',
        canActivate: [roleGuard(['BUYER', 'SELLER'])],
        loadComponent: () => import('./features/dashboard/buyer-reviews.component').then((m) => m.BuyerReviewsComponent),
      },
      {
        path: 'listings',
        canActivate: [roleGuard(['BUYER', 'SELLER'])],
        loadComponent: () => import('./features/dashboard/seller-listings.component').then((m) => m.SellerListingsComponent),
      },
      {
        path: 'bookings',
        canActivate: [roleGuard(['BUYER', 'SELLER'])],
        loadComponent: () => import('./features/dashboard/seller-bookings.component').then((m) => m.SellerBookingsComponent),
      },
      {
        path: 'profile',
        canActivate: [roleGuard(['GARAGE'])],
        loadComponent: () => import('./features/dashboard/garage-profile.component').then((m) => m.GarageProfileComponent),
      },
      {
        path: 'availability',
        canActivate: [roleGuard(['GARAGE'])],
        loadComponent: () => import('./features/dashboard/garage-availability.component').then((m) => m.GarageAvailabilityComponent),
      },
      {
        path: 'inspection/:id',
        canActivate: [roleGuard(['GARAGE'])],
        loadComponent: () => import('./features/dashboard/garage-inspection.component').then((m) => m.GarageInspectionComponent),
      },
      {
        path: 'documents',
        canActivate: [roleGuard(['GARAGE'])],
        loadComponent: () => import('./features/dashboard/garage-documents.component').then((m) => m.GarageDocumentsComponent),
      },
      {
        path: 'garages',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/dashboard/admin-garages.component').then((m) => m.AdminGaragesComponent),
      },
      {
        path: 'users',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/dashboard/admin-users.component').then((m) => m.AdminUsersComponent),
      },
      {
        path: 'packages',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/dashboard/admin-packages.component').then((m) => m.AdminPackagesComponent),
      },
      {
        path: 'analytics',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/dashboard/admin-analytics.component').then((m) => m.AdminAnalyticsComponent),
      },
      {
        path: 'audit',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/dashboard/admin-audit.component').then((m) => m.AdminAuditComponent),
      },
    ],
  },
  {
    path: '404',
    loadComponent: () => import('./features/not-found/not-found.page').then((m) => m.NotFoundPage),
  },
  {
    path: '**',
    redirectTo: '404',
  },
];
