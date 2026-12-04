export interface TunisiaCity {
  name: string;
  latitude: number;
  longitude: number;
}

/** Major Tunisian cities (one per governorate) with approximate centre coordinates. */
export const TUNISIA_CITIES: readonly TunisiaCity[] = [
  { name: 'Tunis', latitude: 36.8065, longitude: 10.1815 },
  { name: 'Ariana', latitude: 36.8625, longitude: 10.1956 },
  { name: 'Ben Arous', latitude: 36.7531, longitude: 10.2189 },
  { name: 'La Manouba', latitude: 36.8101, longitude: 10.0863 },
  { name: 'Nabeul', latitude: 36.4513, longitude: 10.7357 },
  { name: 'Zaghouan', latitude: 36.4029, longitude: 10.1429 },
  { name: 'Bizerte', latitude: 37.2746, longitude: 9.8739 },
  { name: 'Béja', latitude: 36.7256, longitude: 9.1817 },
  { name: 'Jendouba', latitude: 36.5012, longitude: 8.7802 },
  { name: 'Le Kef', latitude: 36.1742, longitude: 8.7049 },
  { name: 'Siliana', latitude: 36.0849, longitude: 9.3708 },
  { name: 'Sousse', latitude: 35.8256, longitude: 10.6084 },
  { name: 'Monastir', latitude: 35.7643, longitude: 10.8113 },
  { name: 'Mahdia', latitude: 35.5047, longitude: 11.0622 },
  { name: 'Kairouan', latitude: 35.6781, longitude: 10.0963 },
  { name: 'Kasserine', latitude: 35.1676, longitude: 8.8365 },
  { name: 'Sidi Bouzid', latitude: 35.0382, longitude: 9.4849 },
  { name: 'Sfax', latitude: 34.7406, longitude: 10.7603 },
  { name: 'Gabès', latitude: 33.8815, longitude: 10.0982 },
  { name: 'Médenine', latitude: 33.3549, longitude: 10.5055 },
  { name: 'Tataouine', latitude: 32.9297, longitude: 10.4518 },
  { name: 'Gafsa', latitude: 34.425, longitude: 8.7842 },
  { name: 'Tozeur', latitude: 33.9197, longitude: 8.1335 },
  { name: 'Kébili', latitude: 33.7044, longitude: 8.969 },
];
