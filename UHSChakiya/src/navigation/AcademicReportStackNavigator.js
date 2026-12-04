import React from 'react';
import { createNativeStackNavigator } from '@react-navigation/native-stack';

import AcademicReportDashboard from '../screens/AcademicReportDashboard';
import NoticeStackNavigator from './NoticeStackNavigator';
import AttendanceStackNavigator from './AttendanceStackNavigator';
import TeacherMarksEntryScreen from '../screens/TeacherMarksEntryScreen';
import ClassResultsScreen from '../screens/ClassResultsScreen';
import ExamScheduleScreen from '../screens/ExamScheduleScreen';
import ResultsPortalScreen from '../screens/ResultsPortalScreen';
import RequireAuth from '../components/RequireAuth';

const Stack = createNativeStackNavigator();

export default function AcademicReportStackNavigator({ navigation }) {
  return (
    <RequireAuth
      allowedRoles={['ROLE_ADMIN', 'ROLE_TEACHER']}
      title="Academic Report"
    >
    <Stack.Navigator
      initialRouteName="AcademicReportDashboardScreen"
      screenOptions={{
        headerShown: false,
        gestureEnabled: true,
        cardStyle: { backgroundColor: 'white' }
      }}
    >
      <Stack.Screen
        name="AcademicReportDashboardScreen"
        component={AcademicReportDashboard}
        options={{ title: 'Academic Report' }}
      />
      <Stack.Screen
        name="NOTICES_FROM_ACADEMIC"
        component={NoticeStackNavigator}
        options={{ title: 'Notices' }}
      />
      <Stack.Screen
        name="ATTENDANCE_FROM_ACADEMIC"
        component={AttendanceStackNavigator}
        options={{ title: 'Attendance' }}
      />
      <Stack.Screen
        name="TEACHER_MARKS_ENTRY"
        component={TeacherMarksEntryScreen}
        options={{ title: 'Upload Marks' }}
      />
      <Stack.Screen
        name="CLASS_RESULTS"
        component={ClassResultsScreen}
        options={{ title: 'Class Results' }}
      />
      <Stack.Screen
        name="EXAM_SCHEDULE"
        component={ExamScheduleScreen}
        options={{ title: 'Exam Schedule' }}
      />
      <Stack.Screen
        name="RESULTS_PORTAL"
        component={ResultsPortalScreen}
        options={{ title: 'Results Portal' }}
      />
    </Stack.Navigator>
    </RequireAuth>
  );
}
