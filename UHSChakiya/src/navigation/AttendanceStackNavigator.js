import React from 'react';
import { createNativeStackNavigator } from '@react-navigation/native-stack';

import AttendanceDashboard from '../screens/AttendanceDashboard';
import MarkAttendanceScreen from '../screens/MarkAttendanceScreen';
import ViewAttendanceScreen from '../screens/ViewAttendanceScreen';
import AttendanceStatsScreen from '../screens/AttendanceStatsScreen';
import RequireAuth from '../components/RequireAuth';

const Stack = createNativeStackNavigator();

export default function AttendanceStackNavigator({ navigation }) {
  return (
    <RequireAuth
      allowedRoles={['ROLE_ADMIN', 'ROLE_TEACHER']}
      title="Attendance Management"
    >
    <Stack.Navigator
      initialRouteName="AttendanceDashboardScreen"
      screenOptions={{
        headerShown: false,
        gestureEnabled: true,
        cardStyle: { backgroundColor: 'white' }
      }}
    >
      <Stack.Screen
        name="AttendanceDashboardScreen"
        component={AttendanceDashboard}
        options={{ title: 'Attendance' }}
      />
      <Stack.Screen
        name="MARK_ATTENDANCE"
        component={MarkAttendanceScreen}
        options={{ title: 'Mark Attendance' }}
      />
      <Stack.Screen
        name="VIEW_ATTENDANCE"
        component={ViewAttendanceScreen}
        options={{ title: 'View Attendance' }}
      />
      <Stack.Screen
        name="ATTENDANCE_STATS"
        component={AttendanceStatsScreen}
        options={{ title: 'Attendance Statistics' }}
      />
    </Stack.Navigator>
    </RequireAuth>
  );
}
