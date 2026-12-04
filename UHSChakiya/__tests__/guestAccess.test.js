jest.mock(
  '@react-native-async-storage/async-storage',
  () => require('@react-native-async-storage/async-storage/jest/async-storage-mock')
);

const mockNavigate = jest.fn();
const mockGoHome = jest.fn();

jest.mock('../src/navigation/navigationService', () => ({
  navigate: (...args) => mockNavigate(...args),
  goHome: (...args) => mockGoHome(...args),
}));

jest.mock('react-native-safe-area-context', () => ({
  useSafeAreaInsets: () => ({ top: 0, bottom: 0, left: 0, right: 0 }),
}));

jest.mock('@react-navigation/native', () => ({
  useFocusEffect: (cb) => {
    const React = require('react');
    React.useEffect(() => {
      const cleanup = cb();
      return typeof cleanup === 'function' ? cleanup : undefined;
    }, [cb]);
  },
}));

jest.mock('../src/hooks/useBackHandler', () => ({
  useExitOnBack: jest.fn(),
}));

jest.mock('lucide-react-native', () => {
  const React = require('react');
  const Icon = (props) => React.createElement('Icon', props);
  return {
    X: Icon,
    Users: Icon,
    BookOpen: Icon,
    GraduationCap: Icon,
    LogOut: Icon,
    User: Icon,
    ShieldCheck: Icon,
    Award: Icon,
    Megaphone: Icon,
    Image: Icon,
    ImageIcon: Icon,
    Home: Icon,
    LogIn: Icon,
    Lock: Icon,
    ShieldAlert: Icon,
    Info: Icon,
    ChevronRight: Icon,
  };
});

jest.mock('../src/components/SubHeader', () => {
  const React = require('react');
  const { Text } = require('react-native');
  return function MockSubHeader({ title }) {
    return React.createElement(Text, null, title);
  };
});

jest.mock('../src/api/noticeService', () => ({
  getActiveNotices: jest.fn(),
}));

jest.mock('../src/services/facultyService', () => ({
  getPublicFaculty: jest.fn(),
  getInitials: (name) => (name ? name.slice(0, 2).toUpperCase() : 'F'),
  formatFacultySubtitle: (t) => t?.appointedSubject || 'Faculty',
}));

jest.mock('../src/services/galleryService', () => ({
  getSchoolBanners: jest.fn(),
}));

import React from 'react';
import { Text } from 'react-native';
import ReactTestRenderer, { act } from 'react-test-renderer';
import { AuthContext } from '../src/auth/AuthContext';
import {
  USER_ROLES,
  isGuestUser,
  getEffectiveRole,
  canAccessFeature,
} from '../src/constants/roles';
import SideMenu from '../src/components/SideMenu';
import RequireAuth from '../src/components/RequireAuth';
import HomeContent from '../src/screens/HomeContent';
import { getActiveNotices } from '../src/api/noticeService';
import { getPublicFaculty } from '../src/services/facultyService';
import { getSchoolBanners } from '../src/services/galleryService';

const collectText = (tree) => {
  const json = tree.toJSON();
  const out = [];
  const walk = (node) => {
    if (!node) return;
    if (typeof node === 'string') {
      out.push(node);
      return;
    }
    if (Array.isArray(node.children)) {
      node.children.forEach(walk);
    }
  };
  walk(json);
  return out.join(' ');
};

describe('Default Guest User permissions & views', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('resolves null user as GUEST with public read-only permissions', () => {
    expect(isGuestUser(null)).toBe(true);
    expect(getEffectiveRole(null)).toBe(USER_ROLES.GUEST);
    expect(canAccessFeature(null, 'notices')).toBe(true);
    expect(canAccessFeature(null, 'results_portal')).toBe(true);
    expect(canAccessFeature(null, 'faculty')).toBe(true);
    expect(canAccessFeature(null, 'admin_exams')).toBe(false);
    expect(canAccessFeature(null, 'mark_attendance')).toBe(false);
  });

  it('shows only Login in SideMenu for GUEST and hides home duplicates and staff links', () => {
    let tree;
    act(() => {
      tree = ReactTestRenderer.create(
        <SideMenu
          isOpen={true}
          onClose={jest.fn()}
          onLogout={jest.fn()}
          userRole={USER_ROLES.GUEST}
          userName="Guest User"
        />
      );
    });

    const text = collectText(tree);
    expect(text).toContain('Login');
    expect(text).not.toContain('Notice Board');
    expect(text).not.toContain('Exam Results Portal');
    expect(text).not.toContain('Our Faculty');
    expect(text).not.toContain('School Gallery');
    expect(text).not.toContain('Admin Dashboard');
    expect(text).not.toContain('Student Dashboard');
    expect(text).not.toContain('Teacher Dashboard');
    expect(text).not.toContain('Logout');
  });

  it('blocks Guest from RequireAuth staff routes and allows authenticated staff', () => {
    let guestTree;
    act(() => {
      guestTree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: null, isGuest: true, role: 'GUEST' }}>
          <RequireAuth allowedRoles={['ROLE_ADMIN', 'ROLE_TEACHER']} title="Students">
            <Text>Protected Student Area</Text>
          </RequireAuth>
        </AuthContext.Provider>
      );
    });

    const guestText = collectText(guestTree);
    expect(guestText).toContain('Staff Login Required');
    expect(guestText).toContain('Go to Login');
    expect(guestText).not.toContain('Protected Student Area');

    let staffTree;
    act(() => {
      staffTree = ReactTestRenderer.create(
        <AuthContext.Provider
          value={{
            user: { role: 'ROLE_TEACHER', token: 'jwt-1' },
            isGuest: false,
            role: 'ROLE_TEACHER',
          }}
        >
          <RequireAuth allowedRoles={['ROLE_ADMIN', 'ROLE_TEACHER']} title="Students">
            <Text>Protected Student Area</Text>
          </RequireAuth>
        </AuthContext.Provider>
      );
    });

    expect(collectText(staffTree)).toContain('Protected Student Area');
  });

  it('renders Notices, Exam Results Portal, and Faculty Teacher Cards on HomeContent for default Guest', async () => {
    getActiveNotices.mockResolvedValue([
      { id: 1, title: 'School Reopening Notice' },
    ]);
    getPublicFaculty.mockResolvedValue([
      { userId: 7, name: 'Rakesh Sharma', appointedSubject: 'Physics', photoUrl: null },
    ]);
    getSchoolBanners.mockResolvedValue([]);

    let tree;
    await act(async () => {
      tree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: null, isGuest: true, role: 'GUEST' }}>
          <HomeContent navigation={{ navigate: mockNavigate }} />
        </AuthContext.Provider>
      );
    });

    const text = collectText(tree);
    expect(text).toContain('School Reopening Notice');
    expect(text).toContain('Exam Results Portal');
    expect(text).toContain('Rakesh Sharma');
    expect(text).toContain('Physics');
  });
});
