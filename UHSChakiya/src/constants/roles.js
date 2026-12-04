// src/constants/roles.js

export const USER_ROLES = {
  ADMIN: 'ADMIN',
  TEACHER: 'TEACHER',
  VIEWER: 'VIEWER',
  GUEST: 'GUEST',
};

export const BACKEND_ROLES = {
  SYSADMIN: 'ROLE_SYSADMIN',
  ADMIN: 'ROLE_ADMIN',
  TEACHER: 'ROLE_TEACHER',
  GUEST: 'GUEST',
};

export const GUEST_ALLOWED_FEATURES = [
  'notices',
  'results_portal',
  'faculty',
  'gallery',
  'banners',
  'exam_schedule',
];

export const ROLE_PERMISSIONS = {
  [USER_ROLES.ADMIN]: ['create', 'read', 'update', 'delete'],
  [USER_ROLES.TEACHER]: ['create', 'read', 'update'],
  [USER_ROLES.VIEWER]: ['read'],
  [USER_ROLES.GUEST]: ['read_public'],
};

export const isGuestUser = (user) => !user || !user.token;

export const getEffectiveRole = (user) =>
  user?.role ? user.role : USER_ROLES.GUEST;

export const canAccessFeature = (user, feature) => {
  const role = getEffectiveRole(user);
  if (role === BACKEND_ROLES.ADMIN || role === BACKEND_ROLES.SYSADMIN) {
    return true;
  }
  if (role === BACKEND_ROLES.TEACHER) {
    return true;
  }
  return GUEST_ALLOWED_FEATURES.includes(feature);
};
