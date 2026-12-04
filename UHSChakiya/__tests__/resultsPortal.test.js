jest.mock(
  '@react-native-async-storage/async-storage',
  () => require('@react-native-async-storage/async-storage/jest/async-storage-mock')
);

let mockFocusCleanups = [];
jest.mock('@react-navigation/native', () => ({
  useFocusEffect: (cb) => {
    const React = require('react');
    React.useEffect(() => {
      const cleanup = cb();
      if (typeof cleanup === 'function') {
        mockFocusCleanups.push(cleanup);
      }
      return cleanup;
    }, [cb]);
  },
}));

jest.mock('lucide-react-native', () => {
  const React = require('react');
  const Icon = (props) => React.createElement('Icon', props);
  return {
    Search: Icon,
    Award: Icon,
    RotateCcw: Icon,
    Share2: Icon,
    CheckCircle2: Icon,
    XCircle: Icon,
  };
});

jest.mock('../src/components/SubHeader', () => {
  const React = require('react');
  const { Text } = require('react-native');
  return function MockSubHeader({ title }) {
    return React.createElement(Text, null, title);
  };
});

jest.mock('../src/components/Dropdown', () => {
  const React = require('react');
  return function MockDropdown() {
    return React.createElement('Dropdown');
  };
});

jest.mock('../src/components/DatePickerInput', () => {
  const React = require('react');
  return function MockDatePicker(props) {
    return React.createElement('DatePickerInput', props);
  };
});

jest.mock('../src/services/examService', () => ({
  getPublishedExams: jest.fn(),
  lookupPublishedResult: jest.fn(),
}));

import React from 'react';
import { TextInput, TouchableOpacity } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import ReactTestRenderer, { act } from 'react-test-renderer';
import { AuthContext } from '../src/auth/AuthContext';
import { getPublishedExams, lookupPublishedResult } from '../src/services/examService';
import { removeUser } from '../src/utils/storage';
import ResultsPortalScreen from '../src/screens/ResultsPortalScreen';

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

describe('ResultsPortalScreen session & cache isolation', () => {
  beforeEach(async () => {
    jest.clearAllMocks();
    mockFocusCleanups = [];
    await AsyncStorage.clear();
  });

  it('does not show stale cached marksheet from AsyncStorage and clears result on logout/blur', async () => {
    await AsyncStorage.setItem(
      'last_viewed_portal_marksheet',
      JSON.stringify({ studentName: 'Stale Student', admissionNumber: 'OLD-1' })
    );

    getPublishedExams.mockResolvedValue([
      {
        examId: 10,
        examName: 'Annual Exam',
        academicYear: '2026-2027',
        publishedClasses: [{ examClassId: 20, className: '10', section: 'A' }],
      },
    ]);

    lookupPublishedResult.mockResolvedValue({
      studentName: 'Aarav Kumar',
      admissionNumber: 'ADM-101',
      className: '10',
      section: 'A',
      rollNumber: '1',
      examName: 'Annual Exam',
      academicYear: '2026-2027',
      totalObtainedMarks: 420,
      totalMaxMarks: 500,
      percentage: 84,
      grade: 'A',
      division: '1st Division',
      passed: true,
      subjects: [],
    });

    let tree;
    await act(async () => {
      tree = ReactTestRenderer.create(
        <AuthContext.Provider value={{ user: { role: 'ROLE_ADMIN', token: 'tok1', schoolId: 2 } }}>
          <ResultsPortalScreen />
        </AuthContext.Provider>
      );
    });

    expect(collectText(tree)).not.toContain('Stale Student');
    expect(await AsyncStorage.getItem('last_viewed_portal_marksheet')).toBeNull();

    // Enter admission number & DOB and look up result
    const admInput = tree.root.findByType(TextInput);
    const dobInput = tree.root.findByType('DatePickerInput');
    await act(async () => {
      admInput.props.onChangeText('ADM-101');
      dobInput.props.onChange('2010-05-10');
    });

    const buttons = tree.root.findAllByType(TouchableOpacity);
    await act(async () => {
      await buttons[0].props.onPress();
    });

    expect(collectText(tree)).toContain('Aarav Kumar');

    // Simulate logout (user becomes null)
    await act(async () => {
      await removeUser();
      tree.update(
        <AuthContext.Provider value={{ user: null }}>
          <ResultsPortalScreen />
        </AuthContext.Provider>
      );
    });

    const textAfterLogout = collectText(tree);
    expect(textAfterLogout).not.toContain('Aarav Kumar');
    expect(tree.root.findByType(TextInput).props.value).toBe('');
  });
});
