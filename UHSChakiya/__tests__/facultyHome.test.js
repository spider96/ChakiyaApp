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
}));

jest.mock('../src/hooks/useBackHandler', () => ({
  useExitOnBack: jest.fn(),
}));

jest.mock('lucide-react-native', () => {
  const React = require('react');
  const Icon = (props) => React.createElement('Icon', props);
  return {
    Megaphone: Icon,
    Info: Icon,
    BookOpen: Icon,
    Users: Icon,
    ImageIcon: Icon,
    ChevronRight: Icon,
    Award: Icon,
  };
});

jest.mock('../src/api/apiClient', () => ({
  get: jest.fn(),
}));

jest.mock('../src/api/noticeService', () => ({
  getActiveNotices: jest.fn(),
}));

import React from 'react';
import { Text } from 'react-native';
import ReactTestRenderer, { act } from 'react-test-renderer';
import apiClient from '../src/api/apiClient';
import { getActiveNotices } from '../src/api/noticeService';
import { AuthContext } from '../src/auth/AuthContext';
import HomeContent from '../src/screens/HomeContent';
import {
  getPublicFaculty,
  getInitials,
  formatFacultySubtitle,
} from '../src/services/facultyService';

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

describe('facultyService & HomeContent Our Faculty', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('fetches public faculty using DEFAULT_SCHOOL_ID = 2 when omitted', async () => {
    const teachers = [{ userId: 10, name: 'Saurabh Kumar', appointedSubject: 'Math', experienceYears: 15 }];
    apiClient.get.mockResolvedValue({ data: { success: true, data: teachers } });

    const result = await getPublicFaculty();

    expect(apiClient.get).toHaveBeenCalledWith('/schools/2/faculty');
    expect(result).toEqual(teachers);
  });

  it('formats initials and subtitles cleanly', () => {
    expect(getInitials('Saurabh Kumar')).toBe('SK');
    expect(getInitials('Ananya')).toBe('AN');
    expect(formatFacultySubtitle({ appointedSubject: 'Math', experienceYears: 15 })).toBe(
      'Math | 15 Years'
    );
    expect(formatFacultySubtitle({ appointedSubject: 'English', classCategory: 'GT (11-12)' })).toBe(
      'English | GT (11-12)'
    );
    expect(formatFacultySubtitle({})).toBe('Faculty');
  });

  it('renders live Our Faculty section on Home for Guest users and navigates to FACULTY', async () => {
    getActiveNotices.mockResolvedValue([]);
    apiClient.get.mockResolvedValue({
      data: {
        success: true,
        data: [
          {
            userId: 10,
            name: 'Saurabh Kumar',
            appointedSubject: 'Mathematics',
            experienceYears: 12,
            photoUrl: null,
          },
          {
            userId: 11,
            name: 'Sunita Verma',
            appointedSubject: 'Science',
            classCategory: 'TGT (9-10)',
            photoUrl: 'http://localhost:8080/api/upload/view?file=sunita.jpg&exp=999&sig=sig',
          },
        ],
      },
    });

    const navigate = jest.fn();
    let tree;
    await act(async () => {
      tree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: null }}>
          <HomeContent navigation={{ navigate }} />
        </AuthContext.Provider>
      );
    });

    expect(apiClient.get).toHaveBeenCalledWith('/schools/2/faculty');
    const renderedText = collectText(tree);
    expect(renderedText).toContain('Our Faculty');
    expect(renderedText).toContain('Saurabh Kumar');
    expect(renderedText).toContain('Mathematics | 12 Years');
    expect(renderedText).toContain('SK');
    expect(renderedText).toContain('Sunita Verma');
    expect(renderedText).toContain('Science | TGT (9-10)');

    // Clicking the Faculty Quick Link tile navigates to FACULTY
    const touchables = tree.root.findAll(
      (node) => typeof node.props?.onPress === 'function'
    );
    const facultyTile = touchables.find((node) =>
      node.findAllByType(Text).some((t) => t.props.children === 'Faculty')
    );
    expect(facultyTile).toBeDefined();
    act(() => {
      facultyTile.props.onPress();
    });
    expect(navigate).toHaveBeenCalledWith('FACULTY', undefined);

    act(() => {
      tree.unmount();
    });
  });
});
