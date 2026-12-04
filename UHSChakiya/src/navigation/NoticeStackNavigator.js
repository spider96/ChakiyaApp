import React from 'react';
import { createNativeStackNavigator } from '@react-navigation/native-stack';

import NoticeScreen from '../screens/NoticeScreen';
import AddNoticeScreen from '../screens/AddNoticeScreen';
import RequireAuth from '../components/RequireAuth';

const Stack = createNativeStackNavigator();

function ProtectedAddNoticeScreen(props) {
  return (
    <RequireAuth allowedRoles={['ROLE_ADMIN']} title="Notice Management">
      <AddNoticeScreen {...props} />
    </RequireAuth>
  );
}

export default function NoticeStackNavigator({ navigation }) {
  return (
    <Stack.Navigator
      initialRouteName="NoticeListScreen"
      screenOptions={{
        headerShown: false,
        gestureEnabled: true,
        contentStyle: { backgroundColor: 'white' }
      }}
    >
      <Stack.Screen
        name="NoticeListScreen"
        component={NoticeScreen}
        options={{ title: 'Notices' }}
      />
      <Stack.Screen
        name="ADD_NOTICE"
        component={ProtectedAddNoticeScreen}
        options={{ title: 'Add Notice' }}
      />
      <Stack.Screen
        name="EDIT_NOTICE"
        component={ProtectedAddNoticeScreen}
        options={{ title: 'Edit Notice' }}
      />
    </Stack.Navigator>
  );
}
