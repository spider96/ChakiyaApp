export const DEFAULT_SCHOOL_ID = 2;

export const getEffectiveSchoolId = (user) => user?.schoolId || DEFAULT_SCHOOL_ID;
