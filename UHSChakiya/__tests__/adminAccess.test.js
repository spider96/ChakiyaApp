jest.mock(
  '@react-native-async-storage/async-storage',
  () => require('@react-native-async-storage/async-storage/jest/async-storage-mock')
);

jest.mock('../src/navigation/navigationService', () => ({
  goHome: jest.fn(),
  navigate: jest.fn(),
}));

jest.mock('@react-navigation/native', () => ({
  useFocusEffect: (cb) => {
    const React = require('react');
    React.useEffect(() => {
      const cleanup = cb();
      return typeof cleanup === 'function' ? cleanup : undefined;
    }, [cb]);
  },
  useNavigation: () => ({ goBack: jest.fn(), navigate: jest.fn() }),
}));

jest.mock('lucide-react-native', () => {
  const React = require('react');
  const Icon = (props) => React.createElement('Icon', props);
  return {
    Layers: Icon,
    Users: Icon,
    GraduationCap: Icon,
    FileText: Icon,
    ClipboardList: Icon,
    ShieldAlert: Icon,
    Plus: Icon,
    BookOpen: Icon,
    Edit3: Icon,
    Power: Icon,
    Trash2: Icon,
    ArrowLeft: Icon,
    Image: Icon,
    ImageIcon: Icon,
    Award: Icon,
  };
});

jest.mock('../src/components/SubHeader', () => {
  const React = require('react');
  const { Text } = require('react-native');
  return function MockSubHeader({ title }) {
    return React.createElement(Text, null, title);
  };
});

jest.mock('../src/services/classService', () => jest.fn());

import React from 'react';
import ReactTestRenderer, { act } from 'react-test-renderer';
import { AuthContext } from '../src/auth/AuthContext';
import useSchoolClasses from '../src/services/classService';
import AdminDashboard from '../src/screens/AdminDashboard';
import ManageClassesScreen from '../src/screens/ManageClassesScreen';
import StudentDashboard from '../src/screens/StudentDashboard';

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

describe('Admin-only Academic Class Management', () => {
  const mockGetAllSchoolClasses = jest.fn();

  beforeEach(() => {
    jest.clearAllMocks();
    mockGetAllSchoolClasses.mockResolvedValue([
      { id: 1, className: '10', section: 'A', academicYear: '2025-2026', active: true },
    ]);
    useSchoolClasses.mockReturnValue({
      getAllSchoolClasses: mockGetAllSchoolClasses,
      addSchoolClass: jest.fn(),
      updateSchoolClass: jest.fn(),
      deactivateSchoolClass: jest.fn(),
      activateSchoolClass: jest.fn(),
      deleteSchoolClass: jest.fn(),
    });
  });

  it('shows Manage Academic Classes in AdminDashboard only for ROLE_ADMIN', () => {
    const navigate = jest.fn();
    let adminTree;
    act(() => {
      adminTree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: { role: 'ROLE_ADMIN', schoolId: 2 } }}>
          <AdminDashboard navigation={{ navigate, getParent: () => ({ navigate }) }} />
        </AuthContext.Provider>
      );
    });
    expect(collectText(adminTree)).toContain('Manage Academic Classes');

    let teacherTree;
    act(() => {
      teacherTree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: { role: 'ROLE_TEACHER', schoolId: 2 } }}>
          <AdminDashboard navigation={{ navigate, getParent: () => ({ navigate }) }} />
        </AuthContext.Provider>
      );
    });
    const teacherText = collectText(teacherTree);
    expect(teacherText).toContain('Admin Access Only');
    expect(teacherText).not.toContain('Manage Academic Classes');
  });

  it('blocks non-admin access on ManageClassesScreen without calling class APIs', async () => {
    let teacherTree;
    await act(async () => {
      teacherTree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: { role: 'ROLE_TEACHER', schoolId: 2 } }}>
          <ManageClassesScreen />
        </AuthContext.Provider>
      );
    });

    expect(mockGetAllSchoolClasses).not.toHaveBeenCalled();
    expect(collectText(teacherTree)).toContain('Admin Access Only');

    let adminTree;
    await act(async () => {
      adminTree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: { role: 'ROLE_ADMIN', schoolId: 2 } }}>
          <ManageClassesScreen />
        </AuthContext.Provider>
      );
    });

    expect(mockGetAllSchoolClasses).toHaveBeenCalledTimes(1);
    expect(collectText(adminTree)).toContain('Add New Class / Section');
  });

  it('removes Manage Classes from StudentDashboard', () => {
    let tree;
    act(() => {
      tree = ReactTestRenderer.create(
        <StudentDashboard navigation={{ navigate: jest.fn(), getParent: () => ({ navigate: jest.fn() }) }} />
      );
    });
    const text = collectText(tree);
    expect(text).toContain('Add Student');
    expect(text).not.toContain('Manage Classes');
  });
});
