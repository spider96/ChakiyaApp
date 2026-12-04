import React, { useContext } from 'react';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { View, Text, StyleSheet } from 'react-native';

import { AuthContext } from '../auth/AuthContext';
import SubHeader from '../components/SubHeader';
import AdminDashboard from '../screens/AdminDashboard';
import ManageClassesScreen from '../screens/ManageClassesScreen';
import AdminGalleryScreen from '../screens/AdminGalleryScreen';
import ManageSubjectsScreen from '../screens/ManageSubjectsScreen';
import AdminExamListScreen from '../screens/AdminExamListScreen';
import AdminExamDetailScreen from '../screens/AdminExamDetailScreen';
import ClassResultsScreen from '../screens/ClassResultsScreen';

const Stack = createNativeStackNavigator();

function AdminRestrictedFallback() {
  return (
    <View style={styles.container}>
      <SubHeader title="Admin Dashboard" />
      <View style={styles.card}>
        <Text style={styles.title}>Access Restricted</Text>
        <Text style={styles.message}>
          Administrator privileges are required to access this section.
        </Text>
      </View>
    </View>
  );
}

export default function AdminStackNavigator() {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  if (!isAdmin) {
    return <AdminRestrictedFallback />;
  }

  return (
    <Stack.Navigator
      initialRouteName="AdminDashboardScreen"
      screenOptions={{
        headerShown: false,
        contentStyle: { backgroundColor: 'white' },
        gestureEnabled: true,
        gestureResponseDistance: 200,
      }}
    >
      <Stack.Screen
        name="AdminDashboardScreen"
        component={AdminDashboard}
        options={{ title: 'Admin Dashboard' }}
      />
      <Stack.Screen
        name="ManageClasses"
        component={ManageClassesScreen}
        options={{ title: 'Manage Academic Classes' }}
      />
      <Stack.Screen
        name="AdminGallery"
        component={AdminGalleryScreen}
        options={{ title: 'Gallery & Banners' }}
      />
      <Stack.Screen
        name="ManageSubjects"
        component={ManageSubjectsScreen}
        options={{ title: 'Master Subjects' }}
      />
      <Stack.Screen
        name="AdminExams"
        component={AdminExamListScreen}
        options={{ title: 'Exam Management' }}
      />
      <Stack.Screen
        name="AdminExamDetail"
        component={AdminExamDetailScreen}
        options={{ title: 'Exam Setup' }}
      />
      <Stack.Screen
        name="ClassResults"
        component={ClassResultsScreen}
        options={{ title: 'Class Results' }}
      />
    </Stack.Navigator>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F8FAFC' },
  card: {
    margin: 20,
    padding: 20,
    backgroundColor: 'white',
    borderRadius: 8,
    elevation: 2,
  },
  title: { fontSize: 18, fontWeight: '700', color: '#B91C1C', marginBottom: 8 },
  message: { fontSize: 14, color: '#475569', lineHeight: 20 },
});
