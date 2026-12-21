// Shared prototype helpers: stylized paper map and stroke icons.
// No external tiles, no libraries. Deterministic geometry.
// Theme comes from <html data-theme="dark">.

// Icon geometry: Lucide v1.91.0 (ISC), 24x24 grid, 2px stroke, round caps.
// https://lucide.dev  |  UI keys are semantic; weather-* is the weather set.
const ICONS = {
  map: '<path d="M14.106 5.553a2 2 0 0 0 1.788 0l3.659-1.83A1 1 0 0 1 21 4.619v12.764a1 1 0 0 1-.553.894l-4.553 2.277a2 2 0 0 1-1.788 0l-4.212-2.106a2 2 0 0 0-1.788 0l-3.659 1.83A1 1 0 0 1 3 19.381V6.618a1 1 0 0 1 .553-.894l4.553-2.277a2 2 0 0 1 1.788 0z"/> <path d="M15 5.764v15"/> <path d="M9 3.236v15"/>',
  clock: '<circle cx="12" cy="12" r="10"/> <path d="M12 6v6l4 2"/>',
  chart: '<path d="M3 3v16a2 2 0 0 0 2 2h16"/> <path d="M18 17V9"/> <path d="M13 17V5"/> <path d="M8 17v-3"/>',
  sliders: '<path d="M10 5H3"/> <path d="M12 19H3"/> <path d="M14 3v4"/> <path d="M16 17v4"/> <path d="M21 12h-9"/> <path d="M21 19h-5"/> <path d="M21 5h-7"/> <path d="M8 10v4"/> <path d="M8 12H3"/>',
  play: '<path d="M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z"/>',
  pause: '<rect x="14" y="3" width="5" height="18" rx="1"/> <rect x="5" y="3" width="5" height="18" rx="1"/>',
  stop: '<rect width="18" height="18" x="3" y="3" rx="2"/>',
  pin: '<path d="M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0"/> <circle cx="12" cy="10" r="3"/>',
  camera: '<path d="M13.997 4a2 2 0 0 1 1.76 1.05l.486.9A2 2 0 0 0 18.003 7H20a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2h1.997a2 2 0 0 0 1.759-1.048l.489-.904A2 2 0 0 1 10.004 4z"/> <circle cx="12" cy="13" r="3"/>',
  music: '<path d="M21 16V3a1 1 0 0 0-1.28-.96l-10 2.917a1 1 0 0 0-.72.96V19"/> <circle cx="18" cy="16" r="3"/> <circle cx="6" cy="19" r="3"/>',
  back: '<path d="m15 18-6-6 6-6"/>',
  next: '<path d="m9 18 6-6-6-6"/>',
  share: '<path d="M12 2v13"/> <path d="m16 6-4-4-4 4"/> <path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8"/>',
  download: '<path d="M12 15V3"/> <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/> <path d="m7 10 5 5 5-5"/>',
  pencil: '<path d="M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z"/> <path d="m15 5 4 4"/>',
  plus: '<path d="M5 12h14"/> <path d="M12 5v14"/>',
  minus: '<path d="M5 12h14"/>',
  sun: '<circle cx="12" cy="12" r="4"/> <path d="M12 2v2"/> <path d="M12 20v2"/> <path d="m4.93 4.93 1.41 1.41"/> <path d="m17.66 17.66 1.41 1.41"/> <path d="M2 12h2"/> <path d="M20 12h2"/> <path d="m6.34 17.66-1.41 1.41"/> <path d="m19.07 4.93-1.41 1.41"/>',
  chev: '<path d="m9 18 6-6-6-6"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  x: '<path d="M18 6 6 18"/> <path d="m6 6 12 12"/>',
  route: '<path d="M9 5h8.5a1 1 0 0 1 0 7h-11a1 1 0 0 0 0 7H15"/> <circle cx="18" cy="19" r="3"/> <circle cx="6" cy="5" r="3"/>',
  target: '<line x1="2" x2="5" y1="12" y2="12"/> <line x1="19" x2="22" y1="12" y2="12"/> <line x1="12" x2="12" y1="2" y2="5"/> <line x1="12" x2="12" y1="19" y2="22"/> <circle cx="12" cy="12" r="7"/>',
  flame: '<path d="M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4"/>',
  lock: '<rect width="18" height="11" x="3" y="11" rx="2" ry="2"/> <path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  calendar: '<path d="M8 2v3"/> <path d="M16 2v3"/> <rect x="3" y="3" width="18" height="18" rx="2"/> <path d="M3 9h18"/>',
  footsteps: '<path d="M4 16v-2.38C4 11.5 2.97 10.5 3 8c.03-2.72 1.49-6 4.5-6C9.37 2 10 3.8 10 5.5c0 3.11-2 5.66-2 8.68V16a2 2 0 1 1-4 0"/> <path d="M20 20v-2.38c0-2.12 1.03-3.12 1-5.62-.03-2.72-1.49-6-4.5-6C14.63 6 14 7.8 14 9.5c0 3.11 2 5.66 2 8.68V20a2 2 0 1 0 4 0"/> <path d="M16 17h4"/> <path d="M4 13h4"/>',
  dog: '<path d="M11.25 16.25h1.5L12 17z"/> <path d="M16 14v.5"/> <path d="M4.42 11.247A13.2 13.2 0 0 0 4 14.556C4 18.728 7.582 21 12 21s8-2.272 8-6.444a11.7 11.7 0 0 0-.493-3.309"/> <path d="M8 14v.5"/> <path d="M8.5 8.5c-.384 1.05-1.083 2.028-2.344 2.5-1.931.722-3.576-.297-3.656-1-.113-.994 1.177-6.53 4-7 1.923-.321 3.651.845 3.651 2.235A7.5 7.5 0 0 1 14 5.277c0-1.39 1.844-2.598 3.767-2.277 2.823.47 4.113 6.006 4 7-.08.703-1.725 1.722-3.656 1-1.261-.472-1.855-1.45-2.239-2.5"/>',
  // weather set
  'weather-clear': '<circle cx="12" cy="12" r="4"/> <path d="M12 2v2"/> <path d="M12 20v2"/> <path d="m4.93 4.93 1.41 1.41"/> <path d="m17.66 17.66 1.41 1.41"/> <path d="M2 12h2"/> <path d="M20 12h2"/> <path d="m6.34 17.66-1.41 1.41"/> <path d="m19.07 4.93-1.41 1.41"/>',
  'weather-partly': '<path d="M12 2v2"/> <path d="m4.93 4.93 1.41 1.41"/> <path d="M20 12h2"/> <path d="m19.07 4.93-1.41 1.41"/> <path d="M15.947 12.65a4 4 0 0 0-5.925-4.128"/> <path d="M13 22H7a5 5 0 1 1 4.9-6H13a3 3 0 0 1 0 6"/>',
  'weather-cloud': '<path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9"/>',
  'weather-rain': '<path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/> <path d="M16 14v6"/> <path d="M8 14v6"/> <path d="M12 16v6"/>',
  'weather-drizzle': '<path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/> <path d="M8 19v1"/> <path d="M8 14v1"/> <path d="M16 19v1"/> <path d="M16 14v1"/> <path d="M12 21v1"/> <path d="M12 16v1"/>',
  'weather-snow': '<path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/> <path d="M8 15h.01"/> <path d="M8 19h.01"/> <path d="M12 17h.01"/> <path d="M12 21h.01"/> <path d="M16 15h.01"/> <path d="M16 19h.01"/>',
  'weather-storm': '<path d="M6 16.326A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 .5 8.973"/> <path d="m13 12-3 5h4l-3 5"/>',
  'weather-fog': '<path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/> <path d="M16 17H7"/> <path d="M17 21H9"/>',
  'weather-wind': '<path d="M12.8 19.6A2 2 0 1 0 14 16H2"/> <path d="M17.5 8a2.5 2.5 0 1 1 2 4H2"/> <path d="M9.8 4.4A2 2 0 1 1 11 8H2"/>',
  'weather-humidity': '<path d="M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5S5 13 5 15a7 7 0 0 0 7 7"/>',
  'weather-temp': '<path d="M14 4v10.54a4 4 0 1 1-4 0V4a2 2 0 0 1 4 0"/>',
  'weather-sunrise': '<path d="M12 3v6"/> <path d="M16 17a4 4 0 0 0-8 0"/> <path d="m19.07 9.93-1.41 1.41"/> <path d="M2 17h2"/> <path d="M20 17h2"/> <path d="M22 21H2"/> <path d="m4.93 9.93 1.41 1.41"/> <path d="m9 6 3-3 3 3"/>',
  'weather-sunset': '<path d="M12 9V3"/> <path d="m15 6-3 3-3-3"/> <path d="M16 17a4 4 0 0 0-8 0"/> <path d="m19.07 9.93-1.41 1.41"/> <path d="M2 17h2"/> <path d="M20 17h2"/> <path d="M22 21H2"/> <path d="m4.93 9.93 1.41 1.41"/>',
  'weather-night': '<path d="M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401"/>',
  // v5 additions (Lucide, ISC)
  house: '<path d="M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8" /> <path d="M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />',
  chevdown: '<path d="m6 9 6 6 6-6" />',
  timer: '<line x1="10" x2="14" y1="2" y2="2" /> <line x1="12" x2="15" y1="14" y2="11" /> <circle cx="12" cy="14" r="8" />',
  gauge: '<path d="m12 14 4-4" /> <path d="M3.34 19a10 10 0 1 1 17.32 0" />',
  bell: '<path d="M10.268 21a2 2 0 0 0 3.464 0" /> <path d="M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326" />',
  bellOff: '<path d="M10.268 21a2 2 0 0 0 3.464 0" /> <path d="M17 17H4a1 1 0 0 1-.74-1.673C4.59 13.956 6 12.499 6 8a6 6 0 0 1 .258-1.742" /> <path d="m2 2 20 20" /> <path d="M8.668 3.01A6 6 0 0 1 18 8c0 2.687.77 4.653 1.707 6.05" />',
  heartpulse: '<path d="M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5" /> <path d="M3.22 13H9.5l.5-1 2 4.5 2-7 1.5 3.5h5.27" />',
  archive: '<rect width="20" height="5" x="2" y="3" rx="1" /> <path d="M4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8" /> <path d="M10 12h4" />',
  trash: '<path d="M10 11v6" /> <path d="M14 11v6" /> <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6" /> <path d="M3 6h18" /> <path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />',
  palette: '<path d="M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z" /> <circle cx="13.5" cy="6.5" r=".5" fill="currentColor" /> <circle cx="17.5" cy="10.5" r=".5" fill="currentColor" /> <circle cx="6.5" cy="12.5" r=".5" fill="currentColor" /> <circle cx="8.5" cy="7.5" r=".5" fill="currentColor" />',
  info: '<circle cx="12" cy="12" r="10" /> <path d="M12 16v-4" /> <path d="M12 8h.01" />',
  shield: '<path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z" /> <path d="m9 12 2 2 4-4" />',
  trophy: '<path d="M10 14.66V17a1 1 0 0 1-1 1 2 2 0 0 0-2 2v2" /> <path d="M14 14.66V17a1 1 0 0 0 1 1 2 2 0 0 1 2 2v2" /> <path d="M17.916 10H19.5A2.5 2.5 0 0 0 22 7.5V5a1 1 0 0 0-1-1h-3" /> <path d="M4 22h16" /> <path d="M6 9a6 6 0 0 0 12 0V3a1 1 0 0 0-1-1H7a1 1 0 0 0-1 1z" /> <path d="M6.084 10H4.5A2.5 2.5 0 0 1 2 7.5V5a1 1 0 0 1 1-1h3" />',
  trendup: '<path d="M16 7h6v6" /> <path d="m22 7-8.5 8.5-5-5L2 17" />',
  flag: '<path d="M4 22V4a1 1 0 0 1 .4-.8A6 6 0 0 1 8 2c3 0 5 2 7.333 2q2 0 3.067-.8A1 1 0 0 1 20 4v10a1 1 0 0 1-.4.8A6 6 0 0 1 16 16c-3 0-5-2-8-2a6 6 0 0 0-4 1.528" />',
  satellite: '<path d="m13.5 6.5-3.148-3.148a1.205 1.205 0 0 0-1.704 0L6.352 5.648a1.205 1.205 0 0 0 0 1.704L9.5 10.5" /> <path d="M16.5 7.5 19 5" /> <path d="m17.5 10.5 3.148 3.148a1.205 1.205 0 0 1 0 1.704l-2.296 2.296a1.205 1.205 0 0 1-1.704 0L13.5 14.5" /> <path d="M9 21a6 6 0 0 0-6-6" /> <path d="M9.352 10.648a1.205 1.205 0 0 0 0 1.704l2.296 2.296a1.205 1.205 0 0 0 1.704 0l4.296-4.296a1.205 1.205 0 0 0 0-1.704l-2.296-2.296a1.205 1.205 0 0 0-1.704 0z" />',
  ruler: '<path d="M21.3 15.3a2.4 2.4 0 0 1 0 3.4l-2.6 2.6a2.4 2.4 0 0 1-3.4 0L2.7 8.7a2.41 2.41 0 0 1 0-3.4l2.6-2.6a2.41 2.41 0 0 1 3.4 0Z" /> <path d="m14.5 12.5 2-2" /> <path d="m11.5 9.5 2-2" /> <path d="m8.5 6.5 2-2" /> <path d="m17.5 15.5 2-2" />',
  moon: '<path d="M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401" />',
  fileDown: '<path d="M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z" /> <path d="M14 2v5a1 1 0 0 0 1 1h5" /> <path d="M12 18v-6" /> <path d="m9 15 3 3 3-3" />',
  medal: '<path d="M7.21 15 2.66 7.14a2 2 0 0 1 .13-2.2L4.4 2.8A2 2 0 0 1 6 2h12a2 2 0 0 1 1.6.8l1.6 2.14a2 2 0 0 1 .14 2.2L16.79 15" /> <path d="M11 12 5.12 2.2" /> <path d="m13 12 5.88-9.8" /> <path d="M8 7h8" /> <circle cx="12" cy="17" r="5" /> <path d="M12 18v-2h-.5" />',
  arrowUp: '<path d="m5 12 7-7 7 7" /> <path d="M12 19V5" />',
  locate: '<line x1="2" x2="5" y1="12" y2="12" /> <line x1="19" x2="22" y1="12" y2="12" /> <line x1="12" x2="12" y1="2" y2="5" /> <line x1="12" x2="12" y1="19" y2="22" /> <circle cx="12" cy="12" r="7" /> <circle cx="12" cy="12" r="3" />',
  mic: '<path d="M12 19v3" /> <path d="M19 10v2a7 7 0 0 1-14 0v-2" /> <rect x="9" y="2" width="6" height="13" rx="3" />',
  headphones: '<path d="M3 14h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a9 9 0 0 1 18 0v7a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3" />',
  'clock3': '<circle cx="12" cy="12" r="10" /> <path d="M12 6v6h4" />',
  list: '<path d="M3 5h.01" /> <path d="M3 12h.01" /> <path d="M3 19h.01" /> <path d="M8 5h13" /> <path d="M8 12h13" /> <path d="M8 19h13" />',
  calendarDays: '<path d="M8 2v3" /> <path d="M16 2v3" /> <rect x="3" y="3" width="18" height="18" rx="2" /> <path d="M3 9h18" /> <path d="M8 13h.01" /> <path d="M12 13h.01" /> <path d="M16 13h.01" /> <path d="M8 17h.01" /> <path d="M12 17h.01" /> <path d="M16 17h.01" />',
  sparkle: '<path d="M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z" /> <path d="M20 2v4" /> <path d="M22 4h-4" /> <circle cx="4" cy="20" r="2" />',
  mapPin: '<path d="M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0" /> <circle cx="12" cy="10" r="3" />',
  navigation: '<path d="M10.03 15.76a3 3 0 0 0-1.8-1.8l-5.71-2.08a1 1 0 0 1 .1-1.8l17-7a1 1 0 0 1 1.3 1.3l-7 17a1 1 0 0 1-1.86-.04z" />',
  hourglass: '<path d="M5 22h14" /> <path d="M5 2h14" /> <path d="M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22" /> <path d="M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2" />',
  zap: '<path d="M15.914 4a1.5 1.5 0 0 0-2.474-1.561l-9 9A1.5 1.5 0 0 0 5.5 14h4.002a.5.5 0 0 1 .471.666L8.086 20a1.5 1.5 0 0 0 2.475 1.56l9-9A1.5 1.5 0 0 0 18.5 10h-3.997a.5.5 0 0 1-.472-.667z" />',
  award: '<path d="m15.477 12.89 1.515 8.526a.5.5 0 0 1-.81.47l-3.58-2.687a1 1 0 0 0-1.197 0l-3.586 2.686a.5.5 0 0 1-.81-.469l1.514-8.526" /> <circle cx="12" cy="8" r="6" />',
  star: '<path d="M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z" />',
};

function icon(name, size, opts) {
  const s = size || 24;
  const fill = opts && opts.fill ? 'currentColor' : 'none';
  return '<svg width="' + s + '" height="' + s + '" viewBox="0 0 24 24" fill="' + fill + '" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + (ICONS[name] || ICONS.x) + '</svg>';
}

function rng(seed) {
  let s = seed >>> 0;
  return function () {
    s = (s * 1664525 + 1013904223) >>> 0;
    return s / 4294967296;
  };
}

const DARK = document.documentElement.dataset.theme === 'dark';

const PAL_DARK = {
  paper: '#12161C',
  page: '#1A2027',
  block: '#202730',
  blockAlt: '#232B34',
  building: '#29323C',
  buildingAlt: '#2E3843',
  buildingEdge: '#0E1318',
  courtyard: '#1A2027',
  roadEdge: '#2B343D',
  road: '#3F4A55',
  roadMajorLine: '#6A5C45',
  water: '#17313A',
  waterLine: '#2A4C57',
  waterLabel: '#9DBEC9',
  park: '#223528',
  parkLine: '#31513A',
  tree: '#3E5F45',
  path: '#4A4334',
  pathFill: '#3B372B',
  label: '#B6BCAE',
  labelStrong: '#D8D5C9',
  lakeLabel: '#9DBEC9',
  parkLabel: '#A8C79A',
  routeUnder: '#1A2027',
  route: '#FF9A52',
  start: '#EDEAE0',
  ring: '#FF9A52'
};

const PAL_LIGHT = {
  paper: '#F1EEE4',
  page: '#E7E2D5',
  block: '#DFD9C9',
  blockAlt: '#E3DDCF',
  building: '#D2CBB9',
  buildingAlt: '#CBC3B0',
  buildingEdge: '#C2BAA7',
  courtyard: '#F1EEE4',
  roadEdge: '#C9C1AE',
  road: '#FFFDF7',
  roadMajorLine: '#E3D0A9',
  water: '#B7CBD2',
  waterLine: '#9DB9C2',
  waterLabel: '#33505A',
  park: '#C3D4AC',
  parkLine: '#A9C08F',
  tree: '#8FAF72',
  path: '#D8C79C',
  pathFill: '#FFFDF7',
  label: '#686356',
  labelStrong: '#3D3A32',
  lakeLabel: '#33505A',
  parkLabel: '#3E5A33',
  routeUnder: '#F1EEE4',
  route: '#FF8A3D',
  start: '#151A21',
  ring: '#FF8A3D'
};

const P = DARK ? PAL_DARK : PAL_LIGHT;

const ROT = -7 * Math.PI / 180;
const CX = 196, CY = 250;

function rot(x, y) {
  const dx = x - CX, dy = y - CY;
  const c = Math.cos(ROT), s = Math.sin(ROT);
  return [CX + dx * c - dy * s, CY + dx * s + dy * c];
}

function pathOf(points) {
  return points.map(function (p, i) {
    const q = rot(p[0], p[1]);
    return (i === 0 ? 'M' : 'L') + q[0].toFixed(1) + ',' + q[1].toFixed(1);
  }).join(' ');
}

function streetGrid(opts) {
  opts = opts || {};
  if (opts.legacy) return legacyGrid();
  return fullGrid();
}

function legacyGrid() {
  const rand = rng(11);
  const CW = 50, CH = 54, ROAD = 10;
  let blocks = '';
  let buildings = '';
  let gxIndex = 0;
  for (let gx = -120; gx < 520; gx += CW) {
    let gyIndex = 0;
    for (let gy = -120; gy < 620; gy += CH) {
      const x = gx + ROAD / 2, y = gy + ROAD / 2, w = CW - ROAD, h = CH - ROAD;
      const tone = (gxIndex + gyIndex) % 3 === 0 ? P.blockAlt : P.block;
      blocks += '<rect x="' + x + '" y="' + y + '" width="' + w + '" height="' + h + '" fill="' + tone + '"/>';
      const split = rand();
      const cells = split < 0.26 ? 4 : split < 0.62 ? 2 : 1;
      for (let ci = 0; ci < cells; ci++) {
        let bx, by, bw, bh;
        if (cells === 1) {
          bx = x + 3; by = y + 3; bw = w - 6; bh = h - 6;
        } else if (cells === 2) {
          bx = x + 3 + (ci * (w - 4)) / 2; by = y + 3; bw = (w - 7) / 2; bh = h - 6;
        } else {
          const qx = ci % 2, qy = Math.floor(ci / 2);
          bx = x + 3 + qx * ((w - 4) / 2); by = y + 3 + qy * ((h - 4) / 2);
          bw = (w - 7) / 2; bh = (h - 7) / 2;
        }
        const fill = rand() < 0.22 ? P.buildingAlt : P.building;
        buildings += '<rect x="' + (bx + 1).toFixed(1) + '" y="' + (by + 1).toFixed(1) + '" width="' + bw.toFixed(1) + '" height="' + bh.toFixed(1) + '" fill="' + P.buildingEdge + '" opacity="0.55"/>';
        buildings += '<rect x="' + bx.toFixed(1) + '" y="' + by.toFixed(1) + '" width="' + bw.toFixed(1) + '" height="' + bh.toFixed(1) + '" fill="' + fill + '"/>';
      }
      gyIndex++;
    }
    gxIndex++;
  }

  let roads = '';
  let labels = '';
  let vIndex = 0;
  for (let gx = -120; gx <= 520; gx += CW) {
    const major = vIndex % 4 === 1;
    const width = major ? 15 : 9;
    roads += '<line x1="' + gx + '" y1="-130" x2="' + gx + '" y2="630" stroke="' + P.roadEdge + '" stroke-width="' + (width + 2) + '"/>';
    roads += '<line x1="' + gx + '" y1="-130" x2="' + gx + '" y2="630" stroke="' + P.road + '" stroke-width="' + width + '"/>';
    if (major) {
      const t = rot(gx, 400);
      labels += '<text x="' + (t[0] + 5).toFixed(1) + '" y="' + (t[1] + 2).toFixed(1) + '" transform="rotate(' + (ROT * 180 / Math.PI - 90).toFixed(1) + ' ' + t[0].toFixed(1) + ' ' + t[1].toFixed(1) + ')" font-family="JetBrains Mono" font-size="5.2" letter-spacing="0.7" fill="' + P.label + '">' + ['MODA CD.', 'BAHARIYE CD.', 'FEVZI PASA', 'SAHIL YOLU'][vIndex % 4] + '</text>';
    }
    vIndex++;
  }
  let hIndex = 0;
  for (let gy = -120; gy <= 620; gy += CH) {
    const major = hIndex % 4 === 2;
    const width = major ? 14 : 9;
    roads += '<line x1="-130" y1="' + gy + '" x2="630" y2="' + gy + '" stroke="' + P.roadEdge + '" stroke-width="' + (width + 2) + '"/>';
    roads += '<line x1="-130" y1="' + gy + '" x2="630" y2="' + gy + '" stroke="' + P.road + '" stroke-width="' + width + '"/>';
    if (major) {
      const t = rot(70, gy);
      labels += '<text x="' + t[0].toFixed(1) + '" y="' + (t[1] - 4).toFixed(1) + '" transform="rotate(' + (ROT * 180 / Math.PI).toFixed(1) + ' ' + t[0].toFixed(1) + ' ' + t[1].toFixed(1) + ')" font-family="JetBrains Mono" font-size="5.2" letter-spacing="0.7" fill="' + P.label + '">' + ['MODA CD.', 'BAHARIYE CD.', 'SAHIL YOLU', 'FEVZI PASA'][hIndex % 4] + '</text>';
    }
    hIndex++;
  }

  const parkPts = [[28, 306], [128, 306], [128, 366], [28, 366]];
  const park = parkPts.map(function (p) { return rot(p[0], p[1]); });
  let parkSvg = '<polygon points="' + park.map(function (p) { return p[0].toFixed(1) + ',' + p[1].toFixed(1); }).join(' ') + '" fill="' + P.park + '"/>';
  parkSvg += '<polygon points="' + park.map(function (p) { return p[0].toFixed(1) + ',' + p[1].toFixed(1); }).join(' ') + '" fill="none" stroke="' + P.parkLine + '" stroke-width="1"/>';
  for (let i = 0; i < 12; i++) {
    const p = rot(36 + (i % 4) * 22 + rand() * 6, 316 + Math.floor(i / 4) * 14 + rand() * 5);
    parkSvg += '<circle cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="2" fill="' + P.tree + '"/>';
  }
  const parkLabel = rot(52, 340);
  parkSvg += '<text x="' + parkLabel[0].toFixed(1) + '" y="' + parkLabel[1].toFixed(1) + '" transform="rotate(' + (ROT * 180 / Math.PI).toFixed(1) + ' ' + parkLabel[0].toFixed(1) + ' ' + parkLabel[1].toFixed(1) + ')" font-family="JetBrains Mono" font-size="5" letter-spacing="0.6" fill="' + P.label + '">MODA PARKI</text>';

  const canal =
    '<path d="M336,-30 L440,-30 L440,560 L318,560 C334,480 326,410 340,340 C354,270 328,160 336,70Z" fill="' + P.water + '"/>' +
    '<path d="M336,-30 C348,80 330,190 340,280 C350,370 326,470 318,560" fill="none" stroke="' + P.waterLine + '" stroke-width="2"/>';

  const shore =
    '<path d="M-140,480 C-10,446 90,480 190,440 C290,400 360,398 460,366" fill="none" stroke="' + P.path + '" stroke-width="17"/>' +
    '<path d="M-140,480 C-10,446 90,480 190,440 C290,400 360,398 460,366" fill="none" stroke="' + P.pathFill + '" stroke-width="13"/>' +
    '<path d="M-140,480 C-10,446 90,480 190,440 C290,400 360,398 460,366" fill="none" stroke="' + P.path + '" stroke-width="1.2" stroke-dasharray="8 8"/>' +
    '<text x="236" y="452" transform="rotate(-20 236 452)" font-family="JetBrains Mono" font-size="5.5" letter-spacing="0.7" fill="' + P.label + '">D400</text>';

  return {
    canvas: '<rect x="-120" y="-120" width="760" height="860" fill="' + P.page + '"/>' + canal,
    grid: '<g transform="rotate(' + (ROT * 180 / Math.PI) + ' ' + CX + ' ' + CY + ')">' +
      blocks + roads + parkSvg + shore + labels + '</g>',
    sea: ''
  };
}

function fullGrid() {
  const rand = rng(11);
  const CW = 64, CH = 60, ROAD = 11;
  let blocks = '';
  let buildings = '';
  let gxIndex = 0;
  for (let gx = -120; gx < 520; gx += CW) {
    let gyIndex = 0;
    for (let gy = -120; gy < 620; gy += CH) {
      const x = gx + ROAD / 2, y = gy + ROAD / 2, w = CW - ROAD, h = CH - ROAD;
      const tone = (gxIndex + gyIndex) % 3 === 0 ? P.blockAlt : P.block;
      blocks += '<rect x="' + x + '" y="' + y + '" width="' + w + '" height="' + h + '" fill="' + tone + '"/>';
      const split = rand();
      const cells = split < 0.24 ? 4 : split < 0.62 ? 2 : 1;
      for (let ci = 0; ci < cells; ci++) {
        let bx, by, bw, bh;
        if (cells === 1) {
          bx = x + 3.5; by = y + 3.5; bw = w - 7; bh = h - 7;
        } else if (cells === 2) {
          bx = x + 3.5 + (ci * (w - 5)) / 2; by = y + 3.5; bw = (w - 8) / 2; bh = h - 7;
        } else {
          const qx = ci % 2, qy = Math.floor(ci / 2);
          bx = x + 3.5 + qx * ((w - 5) / 2); by = y + 3.5 + qy * ((h - 5) / 2);
          bw = (w - 8) / 2; bh = (h - 8) / 2;
        }
        const fill = rand() < 0.22 ? P.buildingAlt : P.building;
        buildings += '<rect x="' + (bx + 1).toFixed(1) + '" y="' + (by + 1).toFixed(1) + '" width="' + bw.toFixed(1) + '" height="' + bh.toFixed(1) + '" fill="' + P.buildingEdge + '" opacity="0.55"/>';
        buildings += '<rect x="' + bx.toFixed(1) + '" y="' + by.toFixed(1) + '" width="' + bw.toFixed(1) + '" height="' + bh.toFixed(1) + '" fill="' + fill + '"/>';
      }
      if (rand() < 0.15) {
        const cw = 16, ch = 12;
        buildings += '<rect x="' + (x + (w - cw) / 2).toFixed(1) + '" y="' + (y + (h - ch) / 2).toFixed(1) + '" width="' + cw + '" height="' + ch + '" fill="' + P.courtyard + '"/>';
      }
      gyIndex++;
    }
    gxIndex++;
  }

  let roads = '';
  let vIndex = 0;
  for (let gx = -120; gx <= 520; gx += CW) {
    const major = vIndex % 3 === 1;
    const width = major ? 16 : 9;
    roads += '<line x1="' + gx + '" y1="-130" x2="' + gx + '" y2="630" stroke="' + P.roadEdge + '" stroke-width="' + (width + 2) + '"/>';
    roads += '<line x1="' + gx + '" y1="-130" x2="' + gx + '" y2="630" stroke="' + P.road + '" stroke-width="' + width + '"/>';
    if (major) {
      roads += '<line x1="' + gx + '" y1="-130" x2="' + gx + '" y2="630" stroke="' + P.roadMajorLine + '" stroke-width="1.1" stroke-dasharray="7 7" opacity="0.85"/>';
    }
    vIndex++;
  }
  let hIndex = 0;
  for (let gy = -120; gy <= 620; gy += CH) {
    const major = hIndex % 3 === 1;
    const width = major ? 16 : 9;
    roads += '<line x1="-130" y1="' + gy + '" x2="630" y2="' + gy + '" stroke="' + P.roadEdge + '" stroke-width="' + (width + 2) + '"/>';
    roads += '<line x1="-130" y1="' + gy + '" x2="630" y2="' + gy + '" stroke="' + P.road + '" stroke-width="' + width + '"/>';
    if (major) {
      roads += '<line x1="-130" y1="' + gy + '" x2="630" y2="' + gy + '" stroke="' + P.roadMajorLine + '" stroke-width="1.1" stroke-dasharray="7 7" opacity="0.85"/>';
    }
    hIndex++;
  }

  const parkPts = [[24, 300], [132, 300], [132, 372], [96, 372], [24, 342]];
  const park = parkPts.map(function (p) { return rot(p[0], p[1]); });
  let parkSvg = '<polygon points="' + park.map(function (p) { return p[0].toFixed(1) + ',' + p[1].toFixed(1); }).join(' ') + '" fill="' + P.park + '"/>';
  parkSvg += '<polygon points="' + park.map(function (p) { return p[0].toFixed(1) + ',' + p[1].toFixed(1); }).join(' ') + '" fill="none" stroke="' + P.parkLine + '" stroke-width="1.2"/>';
  parkSvg += '<path d="M32,330 C60,321 98,340 124,330" fill="none" stroke="' + P.pathFill + '" stroke-width="5" opacity="0.95"/>';
  parkSvg += '<path d="M32,330 C60,321 98,340 124,330" fill="none" stroke="' + P.path + '" stroke-width="1" opacity="0.65"/>';
  const trees = [[40, 314], [58, 320], [78, 313], [98, 321], [116, 314], [46, 352], [70, 354], [92, 352], [114, 348], [36, 336]];
  trees.forEach(function (p) {
    const q = rot(p[0], p[1]);
    parkSvg += '<circle cx="' + q[0].toFixed(1) + '" cy="' + q[1].toFixed(1) + '" r="1.7" fill="' + P.tree + '"/>';
  });

  const shoreD = 'M-140,480 C-10,446 90,480 190,440 C290,400 360,398 460,366';
  const sea = '<path d="' + shoreD + ' L460,700 L-140,700 Z" fill="' + P.water + '"/>';
  const promenade =
    '<path d="' + shoreD + '" fill="none" stroke="' + P.path + '" stroke-width="17"/>' +
    '<path d="' + shoreD + '" fill="none" stroke="' + P.pathFill + '" stroke-width="13"/>' +
    '<path d="' + shoreD + '" fill="none" stroke="' + P.path + '" stroke-width="1.1" stroke-dasharray="8 8"/>' +
    '<path d="M302,409 L302,439" fill="none" stroke="' + P.pathFill + '" stroke-width="4"/>' +
    '<path d="M295,439 L309,439" fill="none" stroke="' + P.pathFill + '" stroke-width="4"/>';

  const groupOpen = '<g transform="rotate(' + (ROT * 180 / Math.PI) + ' ' + CX + ' ' + CY + ')">';

  return {
    canvas: '<rect x="-120" y="-120" width="760" height="860" fill="' + P.page + '"/>',
    grid: groupOpen + blocks + roads + parkSvg + '</g>',
    sea: groupOpen + sea + promenade + '</g>'
  };
}

function mapLabel(x, y, text, opts) {
  opts = opts || {};
  const p = opts.screen ? [x, y] : rot(x, y);
  const size = opts.size || 10.2;
  const fill = opts.fill || P.label;
  const halo = opts.halo || P.paper;
  const weight = opts.weight || 500;
  const ls = opts.ls || 0;
  const anchor = opts.anchor || 'middle';
  let angle = opts.angle || 0;
  if (opts.follow !== false) angle += ROT * 180 / Math.PI;
  const tr = angle ? ' transform="rotate(' + angle.toFixed(2) + ' ' + p[0].toFixed(1) + ' ' + p[1].toFixed(1) + ')"' : '';
  return '<text x="' + p[0].toFixed(1) + '" y="' + p[1].toFixed(1) + '" text-anchor="' + anchor + '" font-family="Instrument Sans" font-size="' + size + '" font-weight="' + weight + '" letter-spacing="' + ls + '" fill="' + fill + '" stroke="' + halo + '" stroke-width="2.2" paint-order="stroke" stroke-linejoin="round"' + tr + '>' + text + '</text>';
}

function mapLabels(box, kind) {
  const out = [];
  function place(x, y, text, opts) {
    opts = opts || {};
    if (opts.kinds && opts.kinds.indexOf(kind) < 0) return;
    const p = rot(x, y);
    const size = opts.size || 10.2;
    const ls = opts.ls || 0;
    const tw = text.length * 0.56 * size + Math.max(0, text.length - 1) * ls;
    const ang = ((opts.angle || 0) + (opts.follow === false ? 0 : ROT * 180 / Math.PI)) * Math.PI / 180;
    const dx = Math.abs(Math.cos(ang)) * tw / 2 + Math.abs(Math.sin(ang)) * size * 0.7;
    const dy = Math.abs(Math.sin(ang)) * tw / 2 + Math.abs(Math.cos(ang)) * size * 0.7;
    if (p[0] - dx < box[0] + 4 || p[0] + dx > box[0] + box[2] - 4) return;
    if (p[1] - dy < box[1] + 4 || p[1] + dy > box[1] + box[3] - 4) return;
    out.push(mapLabel(x, y, text, opts));
  }
  place(52, 232, 'MODA', { size: 11, weight: 600, ls: 1.7, fill: P.labelStrong, follow: false });
  place(52, 320, 'Moda Parkı', { size: 10.6, weight: 600, fill: P.parkLabel, follow: false });
  place(136, 258, 'Moda Cd.', { size: 10.2, angle: -90 });
  place(264, 348, 'Bahariye Cd.', { size: 10.2, angle: -90 });
  place(302, 242, 'Fevzi Paşa Cd.', { size: 10.2, angle: 0 });
  return out.join('');
}

function roundedPath(points, radius) {
  const q = points.map(function (p) { return rot(p[0], p[1]); });
  if (q.length < 3) return pathOf(points);
  function len(a, b) { return Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1])); }
  let d = 'M' + q[0][0].toFixed(1) + ',' + q[0][1].toFixed(1);
  for (let i = 1; i < q.length - 1; i++) {
    const prev = q[i - 1], cur = q[i], next = q[i + 1];
    const l1 = len(prev, cur), l2 = len(cur, next);
    const r = Math.min(radius, l1 / 2, l2 / 2);
    const a = [cur[0] + (prev[0] - cur[0]) / l1 * r, cur[1] + (prev[1] - cur[1]) / l1 * r];
    const b = [cur[0] + (next[0] - cur[0]) / l2 * r, cur[1] + (next[1] - cur[1]) / l2 * r];
    d += ' L' + a[0].toFixed(1) + ',' + a[1].toFixed(1) + ' Q' + cur[0].toFixed(1) + ',' + cur[1].toFixed(1) + ' ' + b[0].toFixed(1) + ',' + b[1].toFixed(1);
  }
  const last = q[q.length - 1];
  d += ' L' + last[0].toFixed(1) + ',' + last[1].toFixed(1);
  return d;
}

function routeFull() {
  return [
    [330, 397], [300, 403], [262, 414], [224, 426], [186, 437], [150, 446], [112, 453],
    [96, 440], [95, 410], [96, 380], [98, 356], [103, 338], [114, 318], [130, 303],
    [160, 301], [200, 300], [200, 240], [232, 241], [264, 240], [264, 180], [296, 181], [328, 180]
  ];
}

function routeSvg(points, opts) {
  const width = opts.width || 4.2;
  const d = roundedPath(points, 7);
  const under = opts.under === false ? '' : '<path d="' + d + '" fill="none" stroke="' + P.routeUnder + '" stroke-width="' + (width + 6) + '" stroke-linecap="round" stroke-linejoin="round"/>';
  const end = points[points.length - 1];
  const start = points[0];
  const e = rot(end[0], end[1]);
  const s = rot(start[0], start[1]);
  return under +
    '<path d="' + d + '" fill="none" stroke="' + P.route + '" stroke-width="' + width + '" stroke-linecap="round" stroke-linejoin="round"/>' +
    '<circle cx="' + s[0].toFixed(1) + '" cy="' + s[1].toFixed(1) + '" r="4" fill="' + P.start + '" stroke="' + P.paper + '" stroke-width="2"/>' +
    '<circle cx="' + e[0].toFixed(1) + '" cy="' + e[1].toFixed(1) + '" r="10" fill="' + P.paper + '"/>' +
    '<circle cx="' + e[0].toFixed(1) + '" cy="' + e[1].toFixed(1) + '" r="5.4" fill="' + P.route + '"/>';
}

function monthRoutes() {
  const rand = rng(23);
  let svg = '';
  for (let r = 0; r < 4; r++) {
    let x = 70 + Math.floor(rand() * 3) * 50;
    let y = 62 + Math.floor(rand() * 2) * 54;
    const pts = [[x, y]];
    for (let i = 0; i < 6; i++) {
      const horiz = i % 2 === 0;
      const dir = rand() < 0.5 ? -1 : 1;
      const steps = 1 + Math.floor(rand() * 2);
      if (horiz) {
        x = Math.max(65, Math.min(280, x + dir * steps * 50));
      } else {
        y = Math.max(62, Math.min(142, y + dir * steps * 54));
      }
      pts.push([x + (rand() - 0.5) * 7, y + (rand() - 0.5) * 7]);
    }
    svg += '<path d="' + pathOf(pts) + '" fill="none" stroke="' + P.route + '" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round" opacity="0.38"/>';
  }
  return svg;
}

function paperMap(opts, el) {
  opts = opts || {};
  const kind = opts.kind || 'home';
  const grid = streetGrid();

  if (kind === 'month') {
    return '<svg class="base" viewBox="0 12 393 176" preserveAspectRatio="xMidYMid slice">' +
      grid.canvas + grid.grid + monthRoutes() + '</svg>';
  }

  const points = routeFull();
  const route = routeSvg(points, { width: kind === 'finish' ? 3.7 : 4.2 });
  let box;

  if (kind === 'home') {
    box = [4, 68, 386, 450];
  } else {
    let minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
    points.forEach(function (p) {
      const q = rot(p[0], p[1]);
      minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]);
      minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
    });
    // v5: pad for the status bar, floating controls (top) and the sheet overlap (bottom)
    const padX = 40;
    const padT = kind === 'live' ? 74 : 62;
    const padB = kind === 'live' ? 48 : 40;
    box = [minX - padX, minY - padT, maxX - minX + padX * 2, maxY - minY + padT + padB];
  }

  const w = el && el.clientWidth ? el.clientWidth : 393;
  const h = el && el.clientHeight ? el.clientHeight : 430;
  const aspect = w / h;
  let bw = box[2], bh = box[3], bx = box[0], by = box[1];
  if (bw / bh > aspect) {
    const nh = bw / aspect;
    by -= (nh - bh) / 2;
    bh = nh;
  } else {
    const nw = bh * aspect;
    bx -= (nw - bw) / 2;
    bw = nw;
  }

  const viewBox = bx.toFixed(0) + ' ' + by.toFixed(0) + ' ' + bw.toFixed(0) + ' ' + bh.toFixed(0);
  const labels = mapLabels([bx, by, bw, bh], kind);

  const end = points[points.length - 1];
  const e = rot(end[0], end[1]);
  const ring = '<circle cx="' + e[0].toFixed(1) + '" cy="' + e[1].toFixed(1) + '" r="13" fill="none" stroke="' + P.ring + '" stroke-width="1" opacity="0.34"/>';

  return '<svg class="base" viewBox="' + viewBox + '" preserveAspectRatio="xMidYMid slice">' +
    grid.canvas + grid.grid + grid.sea + route + labels + ring + '</svg>';
}


// ---- v5 helpers -----------------------------------------------------------

// Goal ruler: 51 ticks, each = 2% of goal, a major tick every 10%.
function buildRuler(el) {
  const pct = Math.max(0, Math.min(100, Number(el.dataset.ruler || 0)));
  const n = 51;
  const head = Math.round(pct / 2);
  let h = '';
  for (let i = 0; i < n; i++) {
    let c = '';
    if (i <= head && pct > 0) c += ' on';
    if (i % 5 === 0) c += ' maj';
    if (i === head && pct > 0 && pct < 100) c += ' cur';
    if (i === n - 1) c += ' end';
    h += '<i class="' + c.trim() + '"></i>';
  }
  el.innerHTML = h;
  el.setAttribute('role', 'img');
  el.setAttribute('aria-label', '%' + pct + ' tamamlandı');
}

function roundedPoly(points, radius) {
  function len(a, b) { return Math.hypot(b[0] - a[0], b[1] - a[1]); }
  let d = 'M' + points[0][0].toFixed(1) + ',' + points[0][1].toFixed(1);
  for (let i = 1; i < points.length - 1; i++) {
    const prev = points[i - 1], cur = points[i], next = points[i + 1];
    const l1 = len(prev, cur), l2 = len(cur, next);
    const r = Math.min(radius, l1 / 2, l2 / 2);
    const a = [cur[0] + (prev[0] - cur[0]) / l1 * r, cur[1] + (prev[1] - cur[1]) / l1 * r];
    const b = [cur[0] + (next[0] - cur[0]) / l2 * r, cur[1] + (next[1] - cur[1]) / l2 * r];
    d += ' L' + a[0].toFixed(1) + ',' + a[1].toFixed(1) + ' Q' + cur[0].toFixed(1) + ',' + cur[1].toFixed(1) + ' ' + b[0].toFixed(1) + ',' + b[1].toFixed(1);
  }
  const last = points[points.length - 1];
  return d + ' L' + last[0].toFixed(1) + ',' + last[1].toFixed(1);
}

// 52x52 route thumbnail: a tiny paper map with the walk drawn on it.
// The walk is a self-avoiding random walk on a 4x4 street grid, retried until
// it spans most of the tile so every thumbnail reads as a real route.
function routeThumb(seed, flavor, dk) {
  const DK = dk === undefined ? DARK : dk;
  const P = DK ? PAL_DARK : PAL_LIGHT;
  const r = rng(seed * 7919 + 13);
  const S = 52, step = 13, off = 6.5;
  const maxRow = flavor === 'sea' ? 2 : 3;
  let best = null;
  for (let attempt = 0; attempt < 40; attempt++) {
    let cx = Math.floor(r() * 4), cy = Math.floor(r() * (maxRow + 1));
    const nodes = [[cx, cy]];
    const used = {};
    const key = function (a, b) { return Math.min(a[0], b[0]) + ',' + Math.min(a[1], b[1]) + (a[0] === b[0] ? 'v' : 'h'); };
    const want = 7 + Math.floor(r() * 3);
    for (let i = 0; i < want; i++) {
      const opts = [[1, 0], [-1, 0], [0, 1], [0, -1]].filter(function (d) {
        const nx = cx + d[0], ny = cy + d[1];
        if (nx < 0 || nx > 3 || ny < 0 || ny > maxRow) return false;
        return !used[key([cx, cy], [nx, ny])];
      });
      if (!opts.length) break;
      const d = opts[Math.floor(r() * opts.length)];
      used[key([cx, cy], [cx + d[0], cy + d[1]])] = 1;
      cx += d[0]; cy += d[1];
      nodes.push([cx, cy]);
    }
    const xs = nodes.map(function (n) { return n[0]; }), ys = nodes.map(function (n) { return n[1]; });
    const spanX = Math.max.apply(null, xs) - Math.min.apply(null, xs);
    const spanY = Math.max.apply(null, ys) - Math.min.apply(null, ys);
    const score = spanX + spanY + nodes.length * 0.1;
    if (!best || score > best.score) best = { nodes: nodes, score: score };
    if (spanX >= 2 && spanY >= 2 && nodes.length >= 7) break;
  }
  const nodes = best.nodes;

  let svg = '<svg viewBox="0 0 ' + S + ' ' + S + '" aria-hidden="true"><rect width="' + S + '" height="' + S + '" fill="' + P.page + '"/>';
  if (flavor === 'park') {
    svg += '<rect x="' + (off + step + 1.5) + '" y="' + (off + 1.5) + '" width="' + (step - 3) + '" height="' + (step * 2 - 3) + '" rx="2.5" fill="' + P.park + '" stroke="' + P.parkLine + '" stroke-width="0.8"/>';
  }
  const rw = DK ? 1.6 : 2.2;
  for (let c = 0; c < 4; c++) {
    const v = off + c * step;
    svg += '<line x1="' + v + '" y1="-2" x2="' + v + '" y2="' + (S + 2) + '" stroke="' + P.road + '" stroke-width="' + rw + '"' + (DK ? ' opacity="0.7"' : '') + '/>';
    svg += '<line x1="-2" y1="' + v + '" x2="' + (S + 2) + '" y2="' + v + '" stroke="' + P.road + '" stroke-width="' + rw + '"' + (DK ? ' opacity="0.7"' : '') + '/>';
  }
  if (flavor === 'sea') {
    svg += '<path d="M-2,40 C12,36 26,44 54,34 L54,54 L-2,54 Z" fill="' + P.water + '"/>';
    svg += '<path d="M-2,40 C12,36 26,44 54,34" fill="none" stroke="' + P.path + '" stroke-width="2" opacity="0.9"/>';
  }
  const pts = nodes.map(function (n) { return [off + n[0] * step, off + n[1] * step]; });
  const d = roundedPoly(pts, 4.5);
  const a = pts[0], b = pts[pts.length - 1];
  svg += '<path d="' + d + '" fill="none" stroke="' + P.routeUnder + '" stroke-width="5.4" stroke-linecap="round" stroke-linejoin="round" opacity="0.9"/>';
  svg += '<path d="' + d + '" fill="none" stroke="' + P.route + '" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round"/>';
  svg += '<circle cx="' + a[0] + '" cy="' + a[1] + '" r="2.5" fill="' + P.start + '" stroke="' + P.paper + '" stroke-width="1.2"/>';
  svg += '<circle cx="' + b[0] + '" cy="' + b[1] + '" r="3.3" fill="' + P.route + '" stroke="' + P.paper + '" stroke-width="1.4"/>';
  return svg + '</svg>';
}

function iconThumb(name, dk) {
  const DK = dk === undefined ? DARK : dk;
  const P = DK ? PAL_DARK : PAL_LIGHT;
  const stroke = DK ? '#99A093' : '#686356';
  return '<svg viewBox="0 0 52 52" aria-hidden="true"><rect width="52" height="52" fill="' + P.page + '"/>' +
    '<g transform="translate(14 14)" fill="none" stroke="' + stroke + '" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' + (ICONS[name] || ICONS.x) + '</g></svg>';
}

document.querySelectorAll('[data-icon]').forEach(function (el) {
  const svg = icon(el.dataset.icon, Number(el.dataset.size || 24), { fill: el.dataset.fill === '1' });
  if (typeof el.className === 'string' && el.className.length) {
    el.innerHTML = svg;
  } else {
    el.outerHTML = svg;
  }
});

document.querySelectorAll('[data-map]').forEach(function (el) {
  el.innerHTML = paperMap({ kind: el.dataset.map, seed: Number(el.dataset.seed || 11) }, el) + el.innerHTML;
});

document.querySelectorAll('[data-ruler]').forEach(buildRuler);
document.querySelectorAll('[data-thumb]').forEach(function (el) {
  const k = el.dataset.thumb;
  const dk = el.closest('.dark-scope') ? true : (el.closest('.light-scope') ? false : undefined);
  el.innerHTML = /^\d+$/.test(k) ? routeThumb(Number(k), el.dataset.flavor || '', dk) : iconThumb(k, dk);
});
