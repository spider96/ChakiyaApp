import React from 'react';
import { createNativeStackNavigator } from '@react-navigation/native-stack';

import TeacherDashboard from '../screens/TeacherDashboard';
import TeacherListScreen from '../screens/TeacherListScreen';
import AddTeacherScreen from '../screens/AddTeacherScreen';
import UpdateTeacherScreen from '../screens/UpdateTeacherScreen';
import RequireAuth from '../components/RequireAuth';

const Stack = createNativeStackNavigator();

export default function TeacherStackNavigator() {
  return (
    <RequireAuth
      allowedRoles={['ROLE_ADMIN', 'ROLE_TEACHER']}
      title="Teacher Management"
    >
    <Stack.Navigator
      initialRouteName="TeacherDashboardScreen"
      screenOptions={{
        headerShown: false,
        gestureEnabled: true,
        contentStyle: { backgroundColor: 'white' },
      }}
    >
      <Stack.Screen
        name="TeacherDashboardScreen"
        component={TeacherDashboard}
        options={{ title: 'Teachers' }}
      />
      <Stack.Screen
        name="TeacherList"
        component={TeacherListScreen}
        options={{ title: 'Teachers Directory' }}
      />
      <Stack.Screen
        name="ADD_TEACHER"
        component={AddTeacherScreen}
        options={{ title: 'Add Teacher' }}
      />
      <Stack.Screen
        name="UPDATE_TEACHER"
        component={UpdateTeacherScreen}
        options={{ title: 'Update Teacher' }}
      />
    </Stack.Navigator>
    </RequireAuth>
  );
}
